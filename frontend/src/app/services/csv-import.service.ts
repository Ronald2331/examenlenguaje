import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { EstadoImportacionCsv, TablaCsvInfo } from '../models/csv-import.model';

@Injectable({
  providedIn: 'root'
})
export class CsvImportService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/clinica-veterinaria/api/csv';

  listarTablas(): Observable<TablaCsvInfo[]> {
    return this.http.get<TablaCsvInfo[]>(`${this.apiUrl}/tablas`, {
      withCredentials: true
    });
  }

  importar(tabla: string, archivo: File): Observable<EstadoImportacionCsv> {
    const formData = new FormData();
    formData.append('tabla', tabla);
    formData.append('archivo', archivo);
    return this.http.post<EstadoImportacionCsv>(`${this.apiUrl}/importar`, formData, {
      withCredentials: true
    });
  }

  consultarEstado(jobId: string): Observable<EstadoImportacionCsv> {
    return this.http.get<EstadoImportacionCsv>(`${this.apiUrl}/estado/${jobId}`, {
      withCredentials: true
    });
  }

  listarHistorial(): Observable<EstadoImportacionCsv[]> {
    return this.http.get<EstadoImportacionCsv[]>(`${this.apiUrl}/historial`, {
      withCredentials: true
    });
  }
}
