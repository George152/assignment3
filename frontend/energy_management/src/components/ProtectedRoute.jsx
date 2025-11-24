import React, { useEffect, useState } from 'react';
import { Navigate, Outlet } from 'react-router-dom';
import authService from '../services/auth';

const ProtectedRoute = ({ allowedRoles }) => {
    const [status, setStatus] = useState({
        checking: true,
        allowed: false,
        role: null,
        reason: null,
    });

    useEffect(() => {
        let active = true;

        const verify = async () => {
            const validation = await authService.validateSession();
            if (!active) return;

            if (!validation.valid) {
                setStatus({ checking: false, allowed: false, role: null, reason: validation.reason });
                return;
            }

            const role = validation.user?.role;
            if (allowedRoles && role && !allowedRoles.includes(role)) {
                setStatus({ checking: false, allowed: false, role, reason: 'forbidden' });
                return;
            }

            setStatus({ checking: false, allowed: true, role, reason: null });
        };

        verify();
        return () => { active = false; };
    }, [allowedRoles]);

    useEffect(() => {
        if (!status.checking && !status.allowed) {
            authService.logout();
        }
    }, [status]);

    if (status.checking) {
        return (
            <div className="d-flex justify-content-center align-items-center py-5">
                Checking permissions...
            </div>
        );
    }

    if (!status.allowed) {
        const permissionReasons = ['forbidden', 'role_mismatch', 'user_mismatch'];
        const message = permissionReasons.includes(status.reason)
            ? 'Permission denied. You are not allowed to access this page.'
            : 'Session invalid or expired. Please log in again.';

        return <Navigate to="/login" state={{ error: message }} replace />;
    }

    return <Outlet />;
};

export default ProtectedRoute;
