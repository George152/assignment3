import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Navbar, Container, Button } from 'react-bootstrap';
import authService from '../services/auth';

const NavigationBar = () => {
    const navigate = useNavigate();
    const user = authService.getCurrentUser();
    const isAuthenticated = !!user;
    const userRole = user?.role;

    const handleLogout = () => {
        authService.logout();
        navigate('/login');
    };

    return (
        <Navbar bg="primary" variant="dark" className="py-3 shadow-sm">
            <Container>
                <Navbar.Brand as={Link} to={isAuthenticated ? (userRole === 'ADMIN' ? '/admin' : '/client') : '/login'} className="fw-bold fs-4">
                    ⚡ Energy Manager
                </Navbar.Brand>
                <div className="d-flex align-items-center gap-3">
                    {isAuthenticated ? (
                        <>
                            {userRole === 'ADMIN' && (
                                <Link to="/admin" className="text-decoration-none">
                                    <Button variant="light" className="fw-semibold">
                                        Admin Dashboard
                                    </Button>
                                </Link>
                            )}
                            {userRole === 'CLIENT' && (
                                <Link to="/client" className="text-decoration-none">
                                    <Button variant="light" className="fw-semibold">
                                        My Devices
                                    </Button>
                                </Link>
                            )}
                            <Button onClick={handleLogout} variant="outline-light" className="fw-semibold">
                                Logout
                            </Button>
                        </>
                    ) : (
                        <>
                            <Link to="/login" className="text-decoration-none">
                                <Button variant="light" className="fw-semibold">
                                    Login
                                </Button>
                            </Link>
                            <Link to="/register" className="text-decoration-none">
                                <Button variant="outline-light" className="fw-semibold">
                                    Register
                                </Button>
                            </Link>
                        </>
                    )}
                </div>
            </Container>
        </Navbar>
    );
};

export default NavigationBar;
