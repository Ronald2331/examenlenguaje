export interface TablaCsvInfo {
  nombre: string;
  descripcion: string;
  columnas: string[];
  registrosActuales: number;
}

export interface ErrorImportacionCsv {
  fila: number;
  tipo: string;
  motivo: string;
  contenido: string;
}

export interface EstadoImportacionCsv {
  jobId: string;
  tabla: string;
  nombreArchivo: string;
  estado: 'EN_PROCESO' | 'COMPLETADO' | 'COMPLETADO_CON_ERRORES' | 'ERROR';
  totalRegistros: number;
  procesados: number;
  insertados: number;
  errores: number;
  tiempoMs: number;
  velocidadPorSegundo: number;
  mensaje: string;
  erroresOmitidos: number;
  detalleErrores: ErrorImportacionCsv[];
}
