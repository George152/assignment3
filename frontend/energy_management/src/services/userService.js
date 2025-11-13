import axios from 'axios';

const API_URL = '/api/users';

const getAll = () => {
    return axios.get(`${API_URL}/people`);
};

const getById = (id) => {
    return axios.get(`${API_URL}/people/${id}`);
};

const create = (data) => {
    return axios.post(`${API_URL}/people`, data);
};

const update = (id, data) => {
    return axios.patch(`${API_URL}/people/${id}`, data);
};

const remove = (id) => {
    return axios.delete(`${API_URL}/people/${id}`);
};

const getDevicesForUser = (userId) => {
    return axios.get(`${API_URL}/people/${userId}/devices`);
};

const changeRole = (userId, role) => {
    return axios.put(`${API_URL}/${userId}/role`, null, {
        params: { role }
    });
};

const userService = {
    getAll,
    getById,
    create,
    update,
    remove,
    getDevicesForUser,
    changeRole,
};

export default userService;
