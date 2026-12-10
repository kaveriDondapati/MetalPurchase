package com.Buy.Metal;

import com.Buy.Metal.Dto.AllocationResponse;
import com.Buy.Metal.Enum.AllocationStatus;
import com.Buy.Metal.Repository.AppUserRepository;
import com.Buy.Metal.Repository.CustodyBalanceRepository;
import com.Buy.Metal.Repository.CustomerHoldingRepository;
import com.Buy.Metal.Repository.MetalLedgerRepository;
import com.Buy.Metal.Repository.MetalRepository;
import com.Buy.Metal.Repository.OrderRepository;
import com.Buy.Metal.Security.JwtService;
import com.Buy.Metal.Service.MetalAllocationService;
import com.Buy.Metal.entity.AppUser;
import com.Buy.Metal.entity.CustodyBalance;
import com.Buy.Metal.entity.CustomerHolding;
import com.Buy.Metal.entity.Metal;
import com.Buy.Metal.entity.MetalLedgerEntry;
import com.Buy.Metal.entity.OrderItems;
import com.Buy.Metal.entity.Orders;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class MetalApplicationTests {

	@Autowired
	private WebApplicationContext webApplicationContext;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private FilterChainProxy filterChainProxy;

	@Autowired
	private AppUserRepository appUserRepository;

	@Autowired
	private CustodyBalanceRepository custodyBalanceRepository;

	@Autowired
	private CustomerHoldingRepository customerHoldingRepository;

	@Autowired
	private MetalLedgerRepository metalLedgerRepository;

	@Autowired
	private MetalRepository metalRepository;

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private MetalAllocationService metalAllocationService;

	@Test
	void contextLoads() {
	}

	@Test
	void protectedEndpointAcceptsValidBearerToken() throws Exception {
		String username = "jwt-test-" + UUID.randomUUID();
		jdbcTemplate.update(
				"INSERT INTO app_users (username, email, password, enabled, role) VALUES (?, ?, ?, ?, ?)",
				username,
				username + "@example.com",
				passwordEncoder.encode("test-password"),
				true,
				"ROLE_USER");

		MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
				.addFilters(filterChainProxy)
				.build();
		String token = jwtService.generateToken(username);

		mockMvc.perform(get("/api/metals")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk());
	}

	@Test
	void protectedEndpointRejectsRequestWithoutBearerToken() throws Exception {
		MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
				.addFilters(filterChainProxy)
				.build();

		mockMvc.perform(get("/api/metals"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void custodyAdminEndpointsRejectRegularUsers() throws Exception {
		String username = "custody-user-" + UUID.randomUUID();
		jdbcTemplate.update(
				"INSERT INTO app_users (username, email, password, enabled, role) VALUES (?, ?, ?, ?, ?)",
				username,
				username + "@example.com",
				passwordEncoder.encode("test-password"),
				true,
				"ROLE_USER");

		MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
				.addFilters(filterChainProxy)
				.build();
		String token = jwtService.generateToken(username);

		mockMvc.perform(get("/api/admin/custody")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void paidOrderAllocationUpdatesCustodyHoldingAndLedger() {
		String username = "alloc-" + UUID.randomUUID();
		String orderReference = "MET-" + UUID.randomUUID().toString().replace("-", "");
		AppUser customer = AppUser.builder()
				.username(username)
				.email(username + "@example.com")
				.password(passwordEncoder.encode("test-password"))
				.enabled(true)
				.role("ROLE_USER")
				.build();
		appUserRepository.save(customer);

		Metal metal = metalRepository.save(Metal.builder()
				.name("Gold-" + UUID.randomUUID())
				.active(true)
				.build());
		OrderItems item = OrderItems.builder()
				.metal(metal)
				.purity("22K")
				.productType("JEWELLERY")
				.grams(new BigDecimal("2.0000"))
				.pricePerGram(new BigDecimal("100.0000"))
				.priceDate(LocalDate.now())
				.metalAmount(new BigDecimal("200.00"))
				.makingCharges(new BigDecimal("20.00"))
				.gstAmount(new BigDecimal("6.60"))
				.totalAmount(new BigDecimal("226.60"))
				.build();
		Orders order = Orders.builder()
				.orderReference(orderReference)
				.customerUsername(username)
				.fulfillmentType("DIGITAL")
				.paymentMethod("UPI")
				.orderStatus("PAID")
				.subtotal(new BigDecimal("200.00"))
				.makingCharges(new BigDecimal("20.00"))
				.gstAmount(new BigDecimal("6.60"))
				.totalAmount(new BigDecimal("226.60"))
				.items(new ArrayList<>())
				.build();
		order.addItem(item);
		orderRepository.save(order);
		custodyBalanceRepository.save(CustodyBalance.builder()
				.metal(metal)
				.purity("22K")
				.availableGrams(new BigDecimal("10.0000"))
				.allocatedGrams(BigDecimal.ZERO)
				.build());

		AllocationResponse response = metalAllocationService.allocatePaidOrder(orderReference);

		assertEquals(AllocationStatus.ALLOCATED.name(), response.getAllocationStatus());
		assertEquals(new BigDecimal("8.0000"),
				custodyBalanceRepository.findByMetalIdAndPurity(metal.getId(), "22K")
						.orElseThrow().getAvailableGrams());
		assertEquals(new BigDecimal("2.0000"),
				customerHoldingRepository
						.findByCustomerUsernameOrderByMetal_NameAscPurityAsc(username)
						.get(0)
						.getBalanceGrams());
		MetalLedgerEntry ledgerEntry = metalLedgerRepository
				.findByCustomerUsernameOrderByCreatedAtDesc(username)
				.get(0);
		assertEquals(new BigDecimal("2.0000"), ledgerEntry.getGrams());
	}
}
