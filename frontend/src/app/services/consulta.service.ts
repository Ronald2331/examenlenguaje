import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ConsultaVeterinaria, EspecieOption } from '../models/consulta.model';

@Injectable({
  providedIn: 'root'
})
export class ConsultaService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/clinica-veterinaria/api/consultas';
  private readonly especiesUrl = '/clinica-veterinaria/api/especies';

  listarEspecies(): Observable<EspecieOption[]> {
    return this.http.get<EspecieOption[]>(this.especiesUrl, { withCredentials: true });
  }

  listar(filtroEspecie?: string): Observable<ConsultaVeterinaria[]> {
    let params = new HttpParams();
    if (filtroEspecie && filtroEspecie.trim() !== '') {
      params = params.set('especie', filtroEspecie.trim());
    }
    return this.http.get<ConsultaVeterinaria[]>(this.apiUrl, { params, withCredentials: true });
  }

  obtenerPorId(id: number): Observable<ConsultaVeterinaria> {
    return this.http.get<ConsultaVeterinaria>(`${this.apiUrl}/${id}`, { withCredentials: true });
  }

  crear(consulta: Omit<ConsultaVeterinaria, 'id'>): Observable<ConsultaVeterinaria> {
    return this.http.post<ConsultaVeterinaria>(this.apiUrl, consulta, { withCredentials: true });
  }

  actualizar(id: number, consulta: Omit<ConsultaVeterinaria, 'id'>): Observable<ConsultaVeterinaria> {
    return this.http.put<ConsultaVeterinaria>(`${this.apiUrl}/${id}`, consulta, { withCredentials: true });
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`, { withCredentials: true });
  }
}
