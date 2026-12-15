import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Reserva, ReservaPayload, SalaOption } from '../models/reserva.model';

@Injectable({
  providedIn: 'root'
})
export class ReservaService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/clinica-veterinaria/api/v1/reservas';
  private readonly salasUrl = '/clinica-veterinaria/api/v1/salas';

  listarSalas(): Observable<SalaOption[]> {
    return this.http.get<SalaOption[]>(this.salasUrl, { withCredentials: true });
  }

  listar(salaId?: number | null, estado?: string): Observable<Reserva[]> {
    let params = new HttpParams();
    if (salaId && salaId > 0) {
      params = params.set('salaId', String(salaId));
    }
    if (estado && estado.trim() !== '') {
      params = params.set('estado', estado.trim());
    }
    return this.http.get<Reserva[]>(this.apiUrl, { params, withCredentials: true });
  }

  obtenerPorId(id: number): Observable<Reserva> {
    return this.http.get<Reserva>(`${this.apiUrl}/${id}`, { withCredentials: true });
  }

  crear(payload: ReservaPayload): Observable<Reserva> {
    return this.http.post<Reserva>(this.apiUrl, payload, { withCredentials: true });
  }

  actualizar(id: number, payload: ReservaPayload): Observable<Reserva> {
    return this.http.put<Reserva>(`${this.apiUrl}/${id}`, payload, { withCredentials: true });
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`, { withCredentials: true });
  }
}
