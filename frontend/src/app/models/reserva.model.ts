export type EstadoReserva = 'CONFIRMADA' | 'CANCELADA';

export interface SalaOption {
  id: number;
  nombre: string;
  capacidad: number;
}

export interface Reserva {
  id?: number;
  codigo: string;
  responsable: string;
  fecha: string;
  personas: number;
  valor: number;
  estado: EstadoReserva;
  salaId: number;
  salaNombre?: string;
  salaCapacidad?: number;
}

export interface ReservaPayload {
  codigo: string;
  responsable: string;
  fecha: string;
  personas: number;
  valor: number;
  estado: EstadoReserva;
  salaId: number;
}
