import axios from 'axios';

const API_URL = '/api/users';

const getAll = () => {
    return axios.get(API_URL);
};

const getById = (id) => {
    return axios.get(`${API_URL}/${id}`);
};

const create = (data) => {
    return axios.post(API_URL, data);
};

const update = (id, data) => {
    return axios.put(`${API_URL}/${id}`, data);
};

const remove = (id) => {
    return axios.delete(`${API_URL}/${id}`);
};

const getDevicesForUser = (userId) => {
    return axios.get(`${API_URL}/${userId}/devices`);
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
