package com.Buy.Metal.Service;

import com.Buy.Metal.Exception.ResourceNotFoundException;
import com.Buy.Metal.Repository.OrderRepository;
import com.Buy.Metal.Repository.OrderTrackingRepository;
import com.Buy.Metal.Security.AuthenticatedUser;
import com.Buy.Metal.entity.OrderTracking;
import com.Buy.Metal.entity.OrderTrackingStatus;
import com.Buy.Metal.entity.Orders;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TrackingService {
    private final OrderRepository orderRepository;
    private final OrderTrackingRepository trackingRepository;
    private final AuthenticatedUser authenticatedUser;

    private static final List<OrderTrackingStatus> PHYSICAL_STAGES =
            List.of(
                    OrderTrackingStatus.ORDER_CONFIRMED,
                    OrderTrackingStatus.PARCEL_DISPATCHED,
                    OrderTrackingStatus.OUT_FOR_DELIVERY,
                    OrderTrackingStatus.DELIVERED
            );

    @Transactional
    public com.Buy.Metal.Dto.OrderTracking getTracking(String orderReference) {

        Orders order = getCustomerOrder(orderReference);

        List<OrderTracking> history = trackingRepository
                        .findByOrder_OrderReferenceOrderByUpdatedAtAsc(order.getOrderReference());

        boolean digital = "DIGITAL".equalsIgnoreCase(order.getFulfillmentType());

        List<OrderTrackingStatus> stages = digital
                ? List.of(OrderTrackingStatus.ORDER_CONFIRMED)
                : PHYSICAL_STAGES;

        OrderTrackingStatus latestStatus = history.isEmpty()
                ? null
                : history.get(history.size() - 1).getTrackingStatus();

        List<com.Buy.Metal.Dto.OrderTracking.TrackingStep> steps =
                new ArrayList<>();

        for (OrderTrackingStatus stage : stages) {

            OrderTracking event = history.stream()
                    .filter(h -> h.getTrackingStatus() == stage)
                    .findFirst()
                    .orElse(null);

            steps.add(
                    com.Buy.Metal.Dto.OrderTracking.TrackingStep.builder()
                            .status(stage.name())
                            .completed(event != null)
                            .updatedAt(event != null
                                            ? event.getUpdatedAt()
                                            : null)
//                            .location(event != null
//                                            ? event.getLocation()
//                                            : null)
                            .description(event != null
                                            ? event.getDescription()
                                            : null)
                            .build()
            );
        }

        String currentStatus = latestStatus == null
                ? "PENDING_PAYMENT"
                : latestStatus.name();

        return com.Buy.Metal.Dto.OrderTracking.builder()
                .orderReference(order.getOrderReference())
                .currentStatus(currentStatus)
                .fulfillmentType(order.getFulfillmentType())
                .trackingSteps(steps)
                .build();
    }

    @Transactional
    public void confirmOrderTracking(Orders order) {

        List<OrderTracking> history = trackingRepository
                        .findByOrder_OrderReferenceOrderByUpdatedAtAsc(order.getOrderReference());

        boolean alreadyConfirmed = history.stream()
                .anyMatch(t ->
                        t.getTrackingStatus()
                                == OrderTrackingStatus.ORDER_CONFIRMED
                );

        if (alreadyConfirmed) {
            return;
        }

        saveTrackingEvent(
                order,
                OrderTrackingStatus.ORDER_CONFIRMED,
                null,
                "Order confirmed successfully"
        );
    }

    private Orders getCustomerOrder(String orderReference) {
        String reference = orderReference.trim();
        String customer = authenticatedUser.getUsername();

        return orderRepository
                .findByOrderReference(reference)
                .filter(order -> customer.equals(order.getCustomerUsername()))
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found"));
    }

    private void saveTrackingEvent(
            Orders order,
            OrderTrackingStatus status,
            String location,
            String description
    ) {

        OrderTracking tracking = OrderTracking.builder()
                .order(order)
                .trackingStatus(status)
                .location(location)
                .description(description)
                .build();

        trackingRepository.save(tracking);
    }
}
