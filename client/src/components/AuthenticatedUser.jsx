import React, { useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "@/contexts/AuthContext";

const AuthenticatedUser = ({ children }) => {
  const navigate = useNavigate();

  const { user } = useAuth();

  useEffect(() => {
    // If user is already logged in, redirect based on role
    if (user) {
      try {
        const userData = user;

        // Redirect based on user role
        switch (userData.role) {
          case "admin":
            navigate("/admin/dashboard", { replace: true });
            break;
          case "creator":
            navigate(`/creator/${userData.id}/${userData.email}`, {
              replace: true,
            });
            break;
          case "buyer":
          default:
            navigate(`/buyer/${userData.id}/${userData.email}`, {
              replace: true,
            });
            break;
        }
      } catch (error) {
        console.error("Error handling user data:", error);
      }
    }
  }, [navigate, user]);

  // If user is not authenticated, render the auth page
  return <>{children}</>;
};

export default AuthenticatedUser;
