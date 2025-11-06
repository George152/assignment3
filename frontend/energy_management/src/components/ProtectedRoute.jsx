import React from 'react';
import { Navigate, Outlet } from 'react-router-dom';
import authService from '../services/auth';

const useAuth = () => {
    const user = authService.getCurrentUser();
    return {
        loggedIn: !!user,
        role: user?.role
    };
};

const ProtectedRoute = ({ allowedRoles }) => {
    const { loggedIn, role } = useAuth();

    if (!loggedIn) {
        return <Navigate to="/login" />;
    }

    if (allowedRoles && !allowedRoles.includes(role)) {
        return <Navigate to="/" />; // Or a dedicated "unauthorized" page
    }

    return <Outlet />;
};

export default ProtectedRoute;
