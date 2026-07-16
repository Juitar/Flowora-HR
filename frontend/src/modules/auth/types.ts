export type AuthUser = {
  userId: string
  employeeId: string | null
  employeeNo: string
  realName: string
  tokenVersion: number
}

export type PermissionMenu = {
  id: string
  permissionCode: string
  name: string
  path: string | null
  component: string | null
  icon: string | null
  sortOrder: number
  children: PermissionMenu[]
}

export type Captcha = {
  captchaKey: string
  imageBase64: string
  expiresIn: number
}

export type LoginRequest = {
  employeeNo: string
  password: string
  captchaKey: string
  captchaCode: string
}

export type ChangePasswordRequest = { currentPassword: string; newPassword: string; confirmPassword: string }

export type LoginResponse = {
  accessToken: string
  expiresIn: number
  forceChangePassword: boolean
  userInfo: AuthUser
  roles: string[]
  permissions: string[]
  dataScope: string
  permissionVersion: number
  menus: PermissionMenu[]
}

export type CurrentUserResponse = AuthUser & {
  forceChangePassword: boolean
  roles: string[]
  permissions: string[]
  dataScope: string
  permissionVersion: number
  menus: PermissionMenu[]
}
