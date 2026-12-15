export interface EspecieOption {
  id: number;
  nombre: string;
  descripcion?: string;
}

export interface ConsultaVeterinaria {
  id?: number;
  mascota: string;
  dueno: string;
  especieId?: number | null;
  especie: string;
  motivo: string;
}

export const ESPECIES_DISPONIBLES: string[] = ['Perro', 'Gato', 'Ave', 'Conejo', 'Otro'];
