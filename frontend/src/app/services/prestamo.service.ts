import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthService } from './auth.service';
import { LibroOption, Prestamo, PrestamoPayload } from '../models/prestamo.model';

@Injectable({
  providedIn: 'root'
})
export class PrestamoService {
  private readonly http = inject(HttpClient);
  private readonly authService = inject(AuthService);
  private readonly apiUrl = '/biblioteca/api/v1/prestamos';
  private readonly librosUrl = '/biblioteca/api/v1/libros';

  listarLibros(): Observable<LibroOption[]> {
    return this.http.get<LibroOption[]>(this.librosUrl, {
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }

  listar(libroId?: number | null, estado?: string): Observable<Prestamo[]> {
    let params = new HttpParams();
    if (libroId && libroId > 0) {
      params = params.set('libroId', String(libroId));
    }
    if (estado && estado.trim() !== '') {
      params = params.set('estado', estado.trim());
    }
    return this.http.get<Prestamo[]>(this.apiUrl, {
      params,
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }

  obtenerPorId(id: number): Observable<Prestamo> {
    return this.http.get<Prestamo>(`${this.apiUrl}/${id}`, {
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }

  crear(payload: PrestamoPayload): Observable<Prestamo> {
    return this.http.post<Prestamo>(this.apiUrl, payload, {
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }

  actualizar(id: number, payload: PrestamoPayload): Observable<Prestamo> {
    return this.http.put<Prestamo>(`${this.apiUrl}/${id}`, payload, {
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`, {
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }
}
