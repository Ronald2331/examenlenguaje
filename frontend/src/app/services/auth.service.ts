import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { LoginRequest, RegistroRequest, UsuarioSesion } from '../models/auth.model';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly authUrl = '/clinica-veterinaria/api/auth';

  login(credenciales: LoginRequest): Observable<UsuarioSesion> {
    return this.http.post<UsuarioSesion>(`${this.authUrl}/login`, credenciales, {
      withCredentials: true
    });
  }

  registrar(datos: RegistroRequest): Observable<UsuarioSesion> {
    return this.http.post<UsuarioSesion>(`${this.authUrl}/registro`, datos, {
      withCredentials: true
    });
  }

  sesion(): Observable<UsuarioSesion> {
    return this.http.get<UsuarioSesion>(`${this.authUrl}/sesion`, {
      withCredentials: true
    });
  }

  cerrarSesion(): Observable<void> {
    return this.http.post<void>(`${this.authUrl}/logout`, {}, {
      withCredentials: true
    });
  }
}
