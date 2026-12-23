export type EstadoPrestamo = 'ACTIVO' | 'DEVUELTO';

export interface LibroOption {
  id: number;
  titulo: string;
  autor: string;
  ejemplares: number;
}

export interface Prestamo {
  id?: number;
  codigo: string;
  lector: string;
  cedula: string;
  fechaPrestamo: string;
  dias: number;
  valor: number;
  estado: EstadoPrestamo;
  libroId: number;
  libroTitulo?: string;
  libroAutor?: string;
  libroEjemplares?: number;
}

export interface PrestamoPayload {
  codigo: string;
  lector: string;
  cedula: string;
  fechaPrestamo: string;
  dias: number;
  valor: number;
  estado: EstadoPrestamo;
  libroId: number;
}
