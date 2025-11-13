import axios from 'axios';

const API_URL = '/api/devices';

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
    return axios.get(`/api/users/people/${userId}/devices`);
};

const assignDeviceToUser = (userId, deviceId) => {
    return axios.put(`/api/users/people/${userId}/devices/${deviceId}`);
};

const unassignDeviceFromUser = (userId, deviceId) => {
    return axios.delete(`/api/users/people/${userId}/devices/${deviceId}`);
};

const deviceService = {
    getAll,
    getById,
    create,
    update,
    remove,
    getDevicesForUser,
    assignDeviceToUser,
    unassignDeviceFromUser,
};

export default deviceService;
