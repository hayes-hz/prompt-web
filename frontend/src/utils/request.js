import axios from 'axios'

// 后端服务地址：本地 9321（开发与 dist 双击演示均直连，后端已开跨域）
const request = axios.create({
  baseURL: 'http://127.0.0.1:9321',
  timeout: 100000
})

// 统一响应处理：code === 200 返回 data，其余直接 reject 并携带 msg
request.interceptors.response.use(
  (res) => {
    const data = res.data
    if (data && data.code === 200) return data
    return Promise.reject(new Error((data && data.msg) || '请求失败'))
  },
  (err) => {
    const msg = err.code === 'ECONNABORTED' ? '请求超时，请稍后重试' : (err.message || '网络异常，请检查后端服务是否启动')
    return Promise.reject(new Error(msg))
  }
)

export default request