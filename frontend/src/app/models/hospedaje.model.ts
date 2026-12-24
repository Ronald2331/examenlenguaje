export type EstadoHospedaje = 'ACTIVO' | 'FINALIZADO';

export interface CanilOption {
  id: number;
  nombre: string;
  tamanio: string;
  capacidad: number;
  tarifaDia: number;
}

export interface Hospedaje {
  id?: number;
  codigo: string;
  mascota: string;
  dueno: string;
  cedula: string;
  fechaIngreso: string;
  dias: number;
  valor: number;
  estado: EstadoHospedaje;
  canilId: number;
  canilNombre?: string;
  canilTamanio?: string;
  canilCapacidad?: number;
  canilTarifaDia?: number;
}

export interface HospedajePayload {
  codigo: string;
  mascota: string;
  dueno: string;
  cedula: string;
  fechaIngreso: string;
  dias: number;
  valor: number;
  estado: EstadoHospedaje;
  canilId: number;
}
