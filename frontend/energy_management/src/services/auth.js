import axios from 'axios';
import { jwtDecode } from 'jwt-decode';

// Ensure Authorization header is set on reload if a token exists
const existingToken = typeof window !== 'undefined' ? localStorage.getItem('token') : null;
if (existingToken) {
    axios.defaults.headers.common['Authorization'] = `Bearer ${existingToken}`;
}

const API_URL = '/api/auth';

const login = async (username, password) => {
    const response = await axios.post(`${API_URL}/login`, { username, password });
    if (response.data) {
        const token = response.data;
        localStorage.setItem('token', token);
        axios.defaults.headers.common['Authorization'] = `Bearer ${token}`;
        
        // Decode token and save user info including role
        try {
            const decoded = jwtDecode(token);
            const user = {
                username: decoded.sub,
                role: decoded.roles,
                id: decoded.userId
            };
            localStorage.setItem('user', JSON.stringify(user));
        } catch (error) {
            console.error("Error decoding token:", error);
        }
    }
    return response.data;
};

const logout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    delete axios.defaults.headers.common['Authorization'];
};

const register = (username, password) => {
    return axios.post(`${API_URL}/register`, { username, password });
};

const getCurrentUser = () => {
    // First check if user data is stored in localStorage
    const storedUser = localStorage.getItem('user');
    if (storedUser) {
        try {
            return JSON.parse(storedUser);
        } catch (error) {
            console.error("Error parsing stored user:", error);
        }
    }
    
    // Fallback to decoding token
    const token = localStorage.getItem('token');
    if (!token) {
        return null;
    }
    try {
        const decoded = jwtDecode(token);
        const user = {
            username: decoded.sub,
            role: decoded.roles,
            id: decoded.userId
        };
        // Save to localStorage for next time
        localStorage.setItem('user', JSON.stringify(user));
        return user;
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
