import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthService } from './auth.service';
import { Reserva, ReservaPayload, SalaOption } from '../models/reserva.model';

@Injectable({
  providedIn: 'root'
})
export class ReservaService {
  private readonly http = inject(HttpClient);
  private readonly authService = inject(AuthService);
  private readonly apiUrl = '/coworking/api/v1/reservas';
  private readonly salasUrl = '/coworking/api/v1/salas';

  listarSalas(): Observable<SalaOption[]> {
    return this.http.get<SalaOption[]>(this.salasUrl, {
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }

  listar(salaId?: number | null, estado?: string): Observable<Reserva[]> {
    let params = new HttpParams();
    if (salaId && salaId > 0) {
      params = params.set('salaId', String(salaId));
    }
    if (estado && estado.trim() !== '') {
      params = params.set('estado', estado.trim());
    }
    return this.http.get<Reserva[]>(this.apiUrl, {
      params,
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }

  obtenerPorId(id: number): Observable<Reserva> {
    return this.http.get<Reserva>(`${this.apiUrl}/${id}`, {
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }

  crear(payload: ReservaPayload): Observable<Reserva> {
    return this.http.post<Reserva>(this.apiUrl, payload, {
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }

  actualizar(id: number, payload: ReservaPayload): Observable<Reserva> {
    return this.http.put<Reserva>(`${this.apiUrl}/${id}`, payload, {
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
