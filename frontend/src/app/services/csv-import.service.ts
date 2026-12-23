import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthService } from './auth.service';
import { EstadoImportacionCsv, TablaCsvInfo } from '../models/csv-import.model';

@Injectable({
  providedIn: 'root'
})
export class CsvImportService {
  private readonly http = inject(HttpClient);
  private readonly authService = inject(AuthService);
  private readonly apiUrl = '/biblioteca/api/csv';

  listarTablas(): Observable<TablaCsvInfo[]> {
    return this.http.get<TablaCsvInfo[]>(`${this.apiUrl}/tablas`, {
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }

  importar(tabla: string, archivo: File): Observable<EstadoImportacionCsv> {
    const formData = new FormData();
    formData.append('tabla', tabla);
    formData.append('archivo', archivo);
    return this.http.post<EstadoImportacionCsv>(`${this.apiUrl}/importar`, formData, {
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }

  consultarEstado(jobId: string): Observable<EstadoImportacionCsv> {
    return this.http.get<EstadoImportacionCsv>(`${this.apiUrl}/estado/${jobId}`, {
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }

  listarHistorial(): Observable<EstadoImportacionCsv[]> {
    return this.http.get<EstadoImportacionCsv[]>(`${this.apiUrl}/historial`, {
      withCredentials: true,
      headers: this.authService.headersAuthorization()
    });
  }
}
