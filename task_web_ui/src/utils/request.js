import axios from 'axios';

const request = axios.create({
    baseURL: 'http://localhost:8080/api', // 对应你后端的启动地址
    timeout: 5000
});

export default request;