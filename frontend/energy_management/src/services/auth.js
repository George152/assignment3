import axios from 'axios';
import { jwtDecode } from 'jwt-decode';

const API_URL = '/api/auth';

// Ensure Authorization header is set on reload if a token exists
const existingToken = typeof window !== 'undefined' ? localStorage.getItem('token') : null;
if (existingToken) {
    axios.defaults.headers.common['Authorization'] = `Bearer ${existingToken}`;
}

const buildUserFromToken = (token) => {
    if (!token) return null;
    try {
        const decoded = jwtDecode(token);
        return {
            username: decoded.sub,
            role: decoded.roles,
            id: decoded.userId
        };
    } catch (error) {
        console.error("Error decoding token:", error);
        return null;
    }
};

const logout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    delete axios.defaults.headers.common['Authorization'];
};

/**
 * Validates the current token with the backend and ensures the frontend role/user
 * cannot be tampered with in localStorage.
 */
const validateSession = async () => {
    const token = localStorage.getItem('token');
    if (!token) {
        return { valid: false, reason: 'missing_token' };
    }

    const decodedUser = buildUserFromToken(token);
    if (!decodedUser) {
        logout();
        return { valid: false, reason: 'invalid_token' };
    }

    try {
        const response = await axios.get(`${API_URL}/validate`, {
            headers: { Authorization: `Bearer ${token}` }
        });
        const backendRole = response.headers['x-user-role'];

        // If backend sends a different role than the JWT, treat it as a tampering attempt
        if (backendRole && backendRole !== decodedUser.role) {
            console.error('Role mismatch between token and backend validation');
            logout();
            return { valid: false, reason: 'role_mismatch' };
        }

        // If someone tampered with the cached user, catch it after token + backend validation
        const storedRaw = localStorage.getItem('user');
        if (storedRaw) {
            try {
                const storedUser = JSON.parse(storedRaw);
                if (storedUser.username !== decodedUser.username || storedUser.role !== (backendRole || decodedUser.role)) {
                    console.warn('Stored user does not match token; possible tampering.');
                    logout();
                    return { valid: false, reason: 'user_mismatch' };
                }
            } catch (err) {
                console.error('Failed parsing stored user', err);
            }
        }

        const safeUser = { ...decodedUser, role: backendRole || decodedUser.role };
        localStorage.setItem('user', JSON.stringify(safeUser));
        return { valid: true, user: safeUser };
    } catch (error) {
        console.error("Token validation failed:", error);
        logout();
        return { valid: false, reason: 'backend_rejected' };
    }
};

const login = async (username, password) => {
    const response = await axios.post(`${API_URL}/login`, { username, password });
    if (response.data) {
        const token = response.data;
        localStorage.setItem('token', token);
        axios.defaults.headers.common['Authorization'] = `Bearer ${token}`;

        // Validate with backend and persist trusted user info
        const validation = await validateSession();
        if (!validation.valid) {
            throw new Error('Invalid login session');
        }
    }
    return response.data;
};

const register = (username, password) => {
    return axios.post(`${API_URL}/register`, { username, password });
};

const getCurrentUser = () => {
    // Always rebuild from token to prevent role tampering in localStorage
    const token = localStorage.getItem('token');
    if (!token) {
        return null;
    }

    const userFromToken = buildUserFromToken(token);
    if (!userFromToken) {
        logout();
        return null;
    }

    // Overwrite any modified localStorage user with token-derived data
    localStorage.setItem('user', JSON.stringify(userFromToken));
    return userFromToken;
};

const authService = {
    login,
    logout,
    register,
    getCurrentUser,
    validateSession,
};

export default authService;
