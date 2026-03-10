import http from './http'

export interface IdNameOption {
  id: number
  name: string
}

export interface UserOption {
  id: number
  username: string
  displayName: string
}

export const optionsApi = {
  projects() {
    return http.get('/options/projects')
  },
  categories() {
    return http.get('/options/categories')
  },
  departments() {
    return http.get('/options/departments')
  },
  users() {
    return http.get('/options/users')
  },
}
