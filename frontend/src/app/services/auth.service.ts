import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { LoginRequest, RegistroRequest, UsuarioSesion } from '../models/auth.model';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly authUrl = '/clinica-veterinaria/api/auth';

  readonly usuarioActual = signal<UsuarioSesion | null>(null);
  readonly esAdmin = computed(() => (this.usuarioActual()?.rol || '').toUpperCase() === 'ADMIN');

  login(credenciales: LoginRequest): Observable<UsuarioSesion> {
    return this.http.post<UsuarioSesion>(`${this.authUrl}/login`, credenciales, {
      withCredentials: true
    }).pipe(tap((u) => this.usuarioActual.set(u)));
  }

  registrar(datos: RegistroRequest): Observable<UsuarioSesion> {
    return this.http.post<UsuarioSesion>(`${this.authUrl}/registro`, datos, {
      withCredentials: true
    }).pipe(tap((u) => this.usuarioActual.set(u)));
  }

  sesion(): Observable<UsuarioSesion> {
    return this.http.get<UsuarioSesion>(`${this.authUrl}/sesion`, {
      withCredentials: true
    }).pipe(tap((u) => this.usuarioActual.set(u)));
  }

  cerrarSesion(): Observable<void> {
    return this.http.post<void>(`${this.authUrl}/logout`, {}, {
      withCredentials: true
    }).pipe(tap(() => this.usuarioActual.set(null)));
  }

  limpiarSesionLocal(): void {
    this.usuarioActual.set(null);
  }
}
