import React, { createContext, useContext, useState, useEffect } from "react";
import { apiConfig } from "@/config/api";
import apiFetch from "@/lib/api";
import { useAuth } from "@/contexts/AuthContext";

const CartContext = createContext();

export const useCart = () => useContext(CartContext);

export const CartProvider = ({ children }) => {
  const [cart, setCart] = useState([]);
  const [creatorId, setCreatorId] = useState(null);
  const { user } = useAuth();

  const fetchCart = async () => {
    if (!user) return;
    const res = await apiFetch(apiConfig.endpoints.cart.get);
    if (res.ok) {
      const data = await res.json();
      setCart(Array.isArray(data.cart) ? data.cart : []);
      setCreatorId(data.creatorId || null);
    }
  };

  useEffect(() => {
    fetchCart();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user]);

  const addToCart = async (contentId, contentCreatorId) => {
    if (!user) return;
    // Restrict to single creator
    if (creatorId && creatorId !== contentCreatorId) {
      alert("You can only add items from one creator at a time.");
      return;
    }
    await apiFetch(apiConfig.endpoints.cart.add, {
      method: "POST",
      body: JSON.stringify({ contentId, creatorId: contentCreatorId }),
    });
    setCart((prev) => [...new Set([...prev, contentId])]);
    setCreatorId(contentCreatorId);
  };

  const removeFromCart = async (contentId) => {
    if (!user) return;
    await apiFetch(apiConfig.endpoints.cart.remove, {
      method: "POST",
      body: JSON.stringify({ contentId }),
    });
    setCart((prev) => prev.filter((id) => id !== contentId));
    // If cart is empty after removal, clear creatorId
    if (cart.length === 1) setCreatorId(null);
  };

  const clearCart = async () => {
    if (!user) return;
    await apiFetch(apiConfig.endpoints.cart.clear, {
      method: "POST",
    });
    setCart([]);
    setCreatorId(null);
  };

  return (
    <CartContext.Provider
      value={{
        cart,
        creatorId,
        addToCart,
        removeFromCart,
        clearCart,
        fetchCart,
      }}
    >
      {children}
    </CartContext.Provider>
  );
};
