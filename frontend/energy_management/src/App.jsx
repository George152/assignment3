import React from 'react';
import { BrowserRouter as Router, Route, Routes, Navigate } from 'react-router-dom';
import NavigationBar from './components/NavigationBar';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import AdminPage from './pages/AdminPage';
import ClientPage from './pages/ClientPage';
import DeviceHistoryPage from './pages/DeviceHistoryPage';
import ChatBotPage from './pages/ChatBotPage';
import ChatAdminPage from './pages/ChatAdminPage';
import AdminChatPage from './pages/AdminChatPage';
import { AuthProvider } from './context/AuthContext';
import ProtectedRoute from './components/ProtectedRoute';
import 'bootstrap/dist/css/bootstrap.min.css';
import './App.css';

function App() {
    return (
        <AuthProvider>
            <Router>
                <NavigationBar />
                <Routes>
                    {/* Public Routes */}
                    <Route path="/" element={<Navigate to="/login" replace />} />
                    <Route path="/login" element={<LoginPage />} />
                    <Route path="/register" element={<RegisterPage />} />

                    {/* Protected Admin Routes */}
                    <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
                        <Route path="/admin" element={<AdminPage />} />
                        <Route path="/admin/chat" element={<AdminChatPage />} />
                    </Route>

                    {/* Protected Client Routes */}
                    <Route element={<ProtectedRoute allowedRoles={['CLIENT']} />}>
                        <Route path="/client" element={<ClientPage />} />
                        <Route path="/client/history/:deviceId" element={<DeviceHistoryPage />} />
                        <Route path="/client/chat-bot" element={<ChatBotPage />} />
                        <Route path="/client/chat-admin" element={<ChatAdminPage />} />
                    </Route>

                    {/* Catch all - redirect to login */}
                    <Route path="*" element={<Navigate to="/login" replace />} />
                </Routes>
            </Router>
        </AuthProvider>
    );
}

export default App;
