import { useEffect, useState } from "react";

const TOKEN_KEY = "metal_access_token";

async function apiRequest(path, options = {}) {
  const token = localStorage.getItem(TOKEN_KEY);
  const response = await fetch(path, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options.headers,
    },
  });

  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = text;
    }
  }

  if (!response.ok) {
    const message =
      typeof data === "object" && data?.message
        ? data.message
        : typeof data === "string"
          ? data
          : `Request failed (${response.status})`;
    throw new Error(message);
  }

  return data;
}

function AuthPanel({ onAuthenticated }) {
  const [mode, setMode] = useState("login");
  const [form, setForm] = useState({
    username: "",
    email: "",
    phoneNumber: "",
    password: "",
  });
  const [status, setStatus] = useState("");
  const [busy, setBusy] = useState(false);

  function updateField(event) {
    setForm((current) => ({
      ...current,
      [event.target.name]: event.target.value,
    }));
  }

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setStatus("");

    try {
      if (mode === "login") {
        const result = await apiRequest("/api/auth/login", {
          method: "POST",
          body: JSON.stringify({
            username: form.username,
            password: form.password,
          }),
        });
        localStorage.setItem(TOKEN_KEY, result.accessToken);
        onAuthenticated(form.username);
      } else {
        await apiRequest("/api/auth/register", {
          method: "POST",
          body: JSON.stringify(form),
        });
        setMode("login");
        setStatus("Account created. You can now sign in.");
      }
    } catch (error) {
      setStatus(error.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="auth-panel">
      <div className="eyebrow">Secure account</div>
      <h1>Buy metal with confidence.</h1>
      <p className="lead">
        Sign in to browse live inventory and manage your metal cart.
      </p>

      <div className="tabs" role="tablist">
        <button
          className={mode === "login" ? "active" : ""}
          onClick={() => setMode("login")}
          type="button"
        >
          Sign in
        </button>
        <button
          className={mode === "register" ? "active" : ""}
          onClick={() => setMode("register")}
          type="button"
        >
          Create account
        </button>
      </div>

      <form onSubmit={submit}>
        <label>
          Username
          <input
            name="username"
            value={form.username}
            onChange={updateField}
            required
            autoComplete="username"
          />
        </label>

        {mode === "register" && (
          <>
            <label>
              Email
              <input
                type="email"
                name="email"
                value={form.email}
                onChange={updateField}
                required
                autoComplete="email"
              />
            </label>
            <label>
              Phone number
              <input
                name="phoneNumber"
                value={form.phoneNumber}
                onChange={updateField}
                autoComplete="tel"
              />
            </label>
          </>
        )}

        <label>
          Password
          <input
            type="password"
            name="password"
            value={form.password}
            onChange={updateField}
            required
            minLength={mode === "register" ? 8 : undefined}
            autoComplete={mode === "login" ? "current-password" : "new-password"}
          />
        </label>

        <button className="primary" disabled={busy} type="submit">
          {busy ? "Please wait..." : mode === "login" ? "Sign in" : "Register"}
        </button>
      </form>

      {status && <div className="status">{status}</div>}
    </section>
  );
}

function Storefront({ username, onLogout }) {
  const [metals, setMetals] = useState([]);
  const [cart, setCart] = useState(null);
  const [grams, setGrams] = useState("10");
  const [purity, setPurity] = useState("24K");
  const [productType, setProductType] = useState("JEWELLERY");
  const [status, setStatus] = useState("");
  const [busy, setBusy] = useState(false);

  async function loadStore() {
    setBusy(true);
    setStatus("");
    try {
      const [metalData, cartData] = await Promise.all([
        apiRequest("/api/metals"),
        apiRequest("/api/cart/my-cart"),
      ]);
      setMetals(metalData);
      setCart(cartData);
    } catch (error) {
      setStatus(error.message);
    } finally {
      setBusy(false);
    }
  }

  useEffect(() => {
    loadStore();
  }, []);

  async function addToCart(metalName) {
    setBusy(true);
    setStatus("");
    try {
      const result = await apiRequest("/api/cart/add", {
        method: "POST",
        body: JSON.stringify({
          metalName,
          purity,
          productType,
          grams: Number(grams),
        }),
      });
      setCart(result);
      setStatus(`${metalName} added to your cart.`);
    } catch (error) {
      setStatus(error.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="store">
      <header>
        <div>
          <div className="eyebrow">Buy Metal</div>
          <h1>Welcome, {username}</h1>
        </div>
        <button className="secondary" onClick={onLogout} type="button">
          Sign out
        </button>
      </header>

      {status && <div className="status">{status}</div>}

      <section className="controls">
        <label>
          Grams
          <input
            type="number"
            min="0.01"
            step="0.01"
            value={grams}
            onChange={(event) => setGrams(event.target.value)}
          />
        </label>
        <label>
          Purity
          <select value={purity} onChange={(event) => setPurity(event.target.value)}>
            <option>24K</option>
            <option>22K</option>
            <option>18K</option>
          </select>
        </label>
        <label>
          Product type
          <select
            value={productType}
            onChange={(event) => setProductType(event.target.value)}
          >
            <option value="JEWELLERY">Jewellery</option>
            <option value="RAW_MATERIAL">Raw material</option>
            <option value="BISCUIT">Biscuit</option>
          </select>
        </label>
      </section>

      <section>
        <h2>Available metals</h2>
        <div className="metal-grid">
          {metals.map((metal) => (
            <article key={metal.id}>
              <div className="metal-icon">{metal.name.charAt(0)}</div>
              <h3>{metal.name}</h3>
              <p>Active inventory</p>
              <button
                className="primary"
                disabled={busy}
                onClick={() => addToCart(metal.name)}
                type="button"
              >
                Add {grams}g
              </button>
            </article>
          ))}
          {!busy && metals.length === 0 && (
            <p>No active metals are available.</p>
          )}
        </div>
      </section>

      <section className="cart">
        <h2>Your cart</h2>
        {cart?.items?.length ? (
          <>
            <div className="cart-items">
              {cart.items.map((item) => (
                <div key={item.itemId}>
                  <strong>{item.metalName}</strong>
                  <span>
                    {item.grams}g · {item.purity} ·{" "}
                    {item.productType?.replace("_", " ").toLowerCase()}
                  </span>
                  <b>{item.totalAmount}</b>
                </div>
              ))}
            </div>
            <div className="cart-total">
              Estimated total <strong>{cart.estimatedTotal}</strong>
            </div>
          </>
        ) : (
          <p>Your cart is empty.</p>
        )}
      </section>
    </main>
  );
}

export default function App() {
  const [username, setUsername] = useState(
    () => localStorage.getItem("metal_username") || "",
  );

  function authenticate(name) {
    localStorage.setItem("metal_username", name);
    setUsername(name);
  }

  function logout() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem("metal_username");
    setUsername("");
  }

  return username ? (
    <Storefront username={username} onLogout={logout} />
  ) : (
    <AuthPanel onAuthenticated={authenticate} />
  );
}
