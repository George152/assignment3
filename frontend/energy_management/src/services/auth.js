import axios from 'axios';
import { jwtDecode } from 'jwt-decode';

const API_URL = '/api/auth';

const login = async (username, password) => {
    const response = await axios.post(`${API_URL}/login`, { username, password });
    if (response.data) {
        localStorage.setItem('token', response.data);
        axios.defaults.headers.common['Authorization'] = `Bearer ${response.data}`;
    }
    return response.data;
};

const logout = () => {
    localStorage.removeItem('token');
    delete axios.defaults.headers.common['Authorization'];
};

const register = (username, password) => {
    return axios.post(`${API_URL}/register`, { username, password });
};

const getCurrentUser = () => {
    const token = localStorage.getItem('token');
    if (!token) {
        return null;
    }
    try {
        const decoded = jwtDecode(token);
        return {
            username: decoded.sub,
            role: decoded.roles,
            token: token
        };
    } catch (error) {
        console.error("Invalid token:", error);
        logout();
        return null;
    }
};

const authService = {
    login,
    logout,
    register,
    getCurrentUser,
};

export default authService;
