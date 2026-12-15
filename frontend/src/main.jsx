import React, { useEffect, useState } from "react";
import { createRoot } from "react-dom/client";
import "./style.css";

const currency = new Intl.NumberFormat("en-CA", {
  style: "currency",
  currency: "CAD",
});

async function loadProducts(signal) {
  const response = await fetch("/api/products", { signal });
  if (!response.ok) {
    throw new Error(`Could not load products (${response.status}).`);
  }
  return response.json();
}

function ProductCatalog({ products, quantities, onAdd, submitting }) {
  const [search, setSearch] = useState("");
  const query = search.toLowerCase();
  const matches = products.filter((product) =>
    product.name.toLowerCase().includes(query),
  );

  return (
    <div>
      <input
        className="search"
        placeholder="Search products"
        aria-label="Search products"
        value={search}
        onChange={(event) => setSearch(event.target.value)}
      />
      <div className="grid">
        {matches.map((product) => (
          <article key={product.id}>
            <div className="illustration" aria-hidden="true">
              📦
            </div>
            <h2>{product.name}</h2>
            <p>{product.description}</p>
            <div className="actions">
              <strong>{currency.format(product.price)}</strong>
              <button
                disabled={
                  submitting ||
                  product.stock <= 0 ||
                  (quantities[product.id] ?? 0) >= product.stock
                }
                onClick={() => onAdd(product)}
              >
                {product.stock > 0 ? "Add to cart" : "Sold out"}
              </button>
            </div>
            <small>{product.stock} available</small>
          </article>
        ))}
      </div>
    </div>
  );
}

function Cart({ items, quantities, total, onRemove, submitting }) {
  return (
    <>
      <h2>Your cart</h2>
      {items.length === 0 ? (
        <p>Cart is empty.</p>
      ) : (
        items.map((product) => (
          <div className="line" key={product.id}>
            <span>
              {product.name}
              <small>Qty: {quantities[product.id]}</small>
            </span>
            <button
              aria-label={`Remove ${product.name}`}
              disabled={submitting}
              onClick={() => onRemove(product.id)}
            >
              −
            </button>
          </div>
        ))
      )}
      <h3>Total: {currency.format(total)}</h3>
    </>
  );
}

function CheckoutForm({ onSubmit, disabled }) {
  return (
    <form onSubmit={onSubmit}>
      <input required name="customerName" placeholder="Your name" />
      <input required name="email" type="email" placeholder="Email" />
      <button type="submit" disabled={disabled}>
        Create demo order
      </button>
    </form>
  );
}

function App() {
  const [products, setProducts] = useState([]);
  const [quantities, setQuantities] = useState({});
  const [message, setMessage] = useState("");
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    loadProducts(controller.signal)
      .then(setProducts)
      .catch((error) => {
        if (!controller.signal.aborted) {
          setMessage(error.message);
        }
      });
    return () => controller.abort();
  }, []);

  const items = products.filter((product) => quantities[product.id] > 0);
  const total = items.reduce(
    (sum, product) => sum + product.price * quantities[product.id],
    0,
  );
  const itemCount = items.reduce(
    (count, product) => count + quantities[product.id],
    0,
  );

  function addProduct(product) {
    setQuantities((current) => ({
      ...current,
      [product.id]: Math.min(product.stock, (current[product.id] ?? 0) + 1),
    }));
  }

  function removeProduct(productId) {
    setQuantities((current) => ({
      ...current,
      [productId]: Math.max(0, (current[productId] ?? 0) - 1),
    }));
  }

  async function checkout(event) {
    event.preventDefault();
    if (items.length === 0 || submitting) return;

    const customer = Object.fromEntries(new FormData(event.currentTarget));
    setSubmitting(true);
    setMessage("Submitting demo order...");

    try {
      const response = await fetch("/api/orders", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          ...customer,
          items: items.map((product) => ({
            productId: product.id,
            quantity: quantities[product.id],
          })),
        }),
      });
      if (!response.ok) {
        const body = await response.json().catch(() => null);
        throw new Error(body?.error || `Checkout failed (${response.status}).`);
      }

      const order = await response.json();
      const confirmation = `Demo order #${order.orderId} created. Total: ${currency.format(order.total)}. No payment taken.`;
      setMessage(confirmation);
      setQuantities({});

      try {
        setProducts(await loadProducts());
      } catch {
        setMessage(`${confirmation} Could not refresh the catalog.`);
      }
    } catch (error) {
      setMessage(error.message);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main>
      <header>
        <div>
          <h1>Demo Shop</h1>
          <p>
            React + Java Spring Boot · Portfolio storefront (no real payments)
          </p>
        </div>
        <strong>{itemCount} in cart</strong>
      </header>
      <section className="layout">
        <ProductCatalog
          products={products}
          quantities={quantities}
          onAdd={addProduct}
          submitting={submitting}
        />
        <aside>
          <Cart
            items={items}
            quantities={quantities}
            total={total}
            onRemove={removeProduct}
            submitting={submitting}
          />
          <CheckoutForm
            onSubmit={checkout}
            disabled={items.length === 0 || submitting}
          />
          <p role="status">{message}</p>
        </aside>
      </section>
    </main>
  );
}

createRoot(document.getElementById("root")).render(<App />);
