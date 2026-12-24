import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthService } from './auth.service';
import { CanilOption, Hospedaje, HospedajePayload } from '../models/hospedaje.model';

@Injectable({
  providedIn: 'root'
})
export class HospedajeService {
  private readonly http = inject(HttpClient);
  private readonly authService = inject(AuthService);
  private readonly apiUrl = '/guarderia/api/v1/hospedajes';
  private readonly canilesUrl = '/guarderia/api/v1/caniles';

  listarCaniles(): Observable<CanilOption[]> {
    return this.http.get<CanilOption[]>(this.canilesUrl, {
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }

  listar(canilId?: number | null, estado?: string): Observable<Hospedaje[]> {
    let params = new HttpParams();
    if (canilId && canilId > 0) {
      params = params.set('canilId', String(canilId));
    }
    if (estado && estado.trim() !== '') {
      params = params.set('estado', estado.trim());
    }
    return this.http.get<Hospedaje[]>(this.apiUrl, {
      params,
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }

  obtenerPorId(id: number): Observable<Hospedaje> {
    return this.http.get<Hospedaje>(`${this.apiUrl}/${id}`, {
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }

  crear(payload: HospedajePayload): Observable<Hospedaje> {
    return this.http.post<Hospedaje>(this.apiUrl, payload, {
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }

  actualizar(id: number, payload: HospedajePayload): Observable<Hospedaje> {
    return this.http.put<Hospedaje>(`${this.apiUrl}/${id}`, payload, {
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
