import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { LoginRequest, RegistroRequest, UsuarioSesion } from '../models/auth.model';

const STORAGE_JWT_KEY = 'biblioteca_jwt_token';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly authUrl = '/biblioteca/api/auth';

  readonly usuarioActual = signal<UsuarioSesion | null>(null);
  readonly tokenJwt = signal<string | null>(this.leerTokenGuardado());
  readonly esAdmin = computed(() => (this.usuarioActual()?.rol || '').toUpperCase() === 'ADMIN');

  login(credenciales: LoginRequest): Observable<UsuarioSesion> {
    return this.http.post<UsuarioSesion>(`${this.authUrl}/login`, credenciales, {
      withCredentials: true
    }).pipe(tap((u) => this.guardarSesion(u)));
  }

  registrar(datos: RegistroRequest): Observable<UsuarioSesion> {
    return this.http.post<UsuarioSesion>(`${this.authUrl}/registro`, datos, {
      withCredentials: true
    }).pipe(tap((u) => this.guardarSesion(u)));
  }

  sesion(): Observable<UsuarioSesion> {
    return this.http.get<UsuarioSesion>(`${this.authUrl}/sesion`, {
      withCredentials: true,
      headers: this.headersAuthorization()
    }).pipe(tap((u) => this.guardarSesion(u)));
  }

  cerrarSesion(): Observable<void> {
    return this.http.post<void>(`${this.authUrl}/logout`, {}, {
      withCredentials: true,
      headers: this.headersAuthorization()
    }).pipe(tap(() => this.limpiarSesionLocal()));
  }

  limpiarSesionLocal(): void {
    this.usuarioActual.set(null);
    this.tokenJwt.set(null);
    if (typeof sessionStorage !== 'undefined') {
      sessionStorage.removeItem(STORAGE_JWT_KEY);
    }
  }

  headersAuthorization(): HttpHeaders {
    const token = this.tokenJwt();
    return token ? new HttpHeaders({ Authorization: `Bearer ${token}` }) : new HttpHeaders();
  }

  private guardarSesion(u: UsuarioSesion): void {
    this.usuarioActual.set(u);
    if (u.token) {
      this.tokenJwt.set(u.token);
      if (typeof sessionStorage !== 'undefined') {
        sessionStorage.setItem(STORAGE_JWT_KEY, u.token);
      }
    }
  }

  private leerTokenGuardado(): string | null {
    if (typeof sessionStorage === 'undefined') {
      return null;
    }
    return sessionStorage.getItem(STORAGE_JWT_KEY);
  }
}
