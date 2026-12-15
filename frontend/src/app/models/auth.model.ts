export type RolUsuario = 'ADMIN' | 'VETERINARIO';

export interface LoginRequest {
  username: string;
  password: string;
}

export interface RegistroRequest extends LoginRequest {
  nombre: string;
  cedula: string;
  rol: RolUsuario;
}

export interface UsuarioSesion {
  username: string;
  nombre: string;
  rol: string;
  cedula?: string;
  token?: string;
}
