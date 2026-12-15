import { Component, OnDestroy, OnInit, computed, inject, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CsvImportService } from '../services/csv-import.service';
import { EstadoImportacionCsv, TablaCsvInfo } from '../models/csv-import.model';

@Component({
  selector: 'app-csv-import',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './csv-import.component.html',
  styleUrl: './csv-import.component.css'
})
export class CsvImportComponent implements OnInit, OnDestroy {
  private readonly csvService = inject(CsvImportService);

  importacionFinalizada = output<void>();

  tablas = signal<TablaCsvInfo[]>([]);
  tablaSeleccionada = signal<string>('consulta_veterinaria');
  archivoSeleccionado = signal<File | null>(null);
  nombreArchivo = signal<string>('');
  tamanoArchivoTexto = signal<string>('');
  cantidadRegistrosArchivo = signal<number>(0);
  analizandoArchivo = signal<boolean>(false);

  subiendo = signal<boolean>(false);
  estadoActual = signal<EstadoImportacionCsv | null>(null);
  historial = signal<EstadoImportacionCsv[]>([]);
  filtroTipoError = signal<string>('');

  notificacionTipo = signal<'exito' | 'advertencia' | 'error' | null>(null);
  notificacionMensaje = signal<string | null>(null);

  private pollingId: ReturnType<typeof setInterval> | null = null;

  tablaActivaInfo = computed(() =>
    this.tablas().find((t) => t.nombre === this.tablaSeleccionada()) ?? null
  );

  porcentajeProgreso = computed(() => {
    const st = this.estadoActual();
    if (!st || st.totalRegistros <= 0) return 0;
    return Math.min(100, Math.round((st.procesados * 100) / st.totalRegistros));
  });

  erroresFiltrados = computed(() => {
    const st = this.estadoActual();
    if (!st?.detalleErrores) return [];
    const filtro = this.filtroTipoError();
    if (!filtro) return st.detalleErrores;
    return st.detalleErrores.filter((e) => e.tipo === filtro);
  });

  ngOnInit(): void {
    this.cargarTablas();
    this.cargarHistorial();
  }

  ngOnDestroy(): void {
    this.detenerPolling();
  }

  cargarTablas(): void {
    this.csvService.listarTablas().subscribe({
      next: (lista) => {
        this.tablas.set(lista);
        if (lista.length > 0 && !lista.some((t) => t.nombre === this.tablaSeleccionada())) {
          this.tablaSeleccionada.set(lista[0].nombre);
        }
      },
      error: (err) => {
        this.mostrarNotificacion('error', err?.error?.mensaje || 'No se pudo obtener el listado de tablas.');
      }
    });
  }

  cargarHistorial(): void {
    this.csvService.listarHistorial().subscribe({
      next: (lista) => this.historial.set(lista),
      error: () => {}
    });
  }

  onArchivoSeleccionado(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    if (file) {
      this.prepararArchivo(file);
    }
  }

  onDropArchivo(event: DragEvent): void {
    event.preventDefault();
    const file = event.dataTransfer?.files?.[0] ?? null;
    if (file) {
      this.prepararArchivo(file);
    }
  }

  onDragOver(event: DragEvent): void {
    event.preventDefault();
  }

  private async prepararArchivo(file: File): Promise<void> {
    this.notificacionTipo.set(null);
    this.notificacionMensaje.set(null);

    if (!file.name.toLowerCase().endsWith('.csv')) {
      this.archivoSeleccionado.set(null);
      this.nombreArchivo.set('');
      this.cantidadRegistrosArchivo.set(0);
      this.mostrarNotificacion('error', 'Error en el archivo CSV: el archivo debe tener extensión .csv.');
      return;
    }

    this.archivoSeleccionado.set(file);
    this.nombreArchivo.set(file.name);
    this.tamanoArchivoTexto.set(this.formatearTamano(file.size));
    this.analizandoArchivo.set(true);

    try {
      const texto = await file.text();
      const lineas = texto.split(/\r?\n/);
      let noVacias = 0;
      for (const linea of lineas) {
        if (linea.trim().length > 0) {
          noVacias++;
        }
      }
      const registros = Math.max(0, noVacias - 1);
      this.cantidadRegistrosArchivo.set(registros);

      if (noVacias === 0) {
        this.mostrarNotificacion('error', 'Error en el archivo CSV: el archivo está vacío.');
      } else if (registros === 0) {
        this.mostrarNotificacion('error', 'Error en el archivo CSV: solo contiene encabezados y 0 registros.');
      }
    } catch {
      this.cantidadRegistrosArchivo.set(0);
      this.mostrarNotificacion('error', 'No se pudo leer el contenido del archivo CSV.');
    } finally {
      this.analizandoArchivo.set(false);
    }
  }

  iniciarImportacion(): void {
    const archivo = this.archivoSeleccionado();
    if (!archivo) {
      this.mostrarNotificacion('error', 'Seleccione un archivo CSV antes de iniciar la importación.');
      return;
    }

    this.detenerPolling();
    this.notificacionTipo.set(null);
    this.notificacionMensaje.set(null);
    this.filtroTipoError.set('');
    this.subiendo.set(true);

    this.csvService.importar(this.tablaSeleccionada(), archivo).subscribe({
      next: (estadoInicial) => {
        this.subiendo.set(false);
        this.estadoActual.set(estadoInicial);
        if (estadoInicial.estado === 'EN_PROCESO') {
          this.iniciarPolling(estadoInicial.jobId);
        } else {
          this.finalizarCiclo(estadoInicial);
        }
      },
      error: (err) => {
        this.subiendo.set(false);
        this.mostrarNotificacion(
          'error',
          err?.error?.mensaje || 'Error en el archivo CSV: no se pudo iniciar la importación.'
        );
      }
    });
  }

  consultarEstadoManual(jobId?: string): void {
    const id = jobId ?? this.estadoActual()?.jobId;
    if (!id) return;

    this.csvService.consultarEstado(id).subscribe({
      next: (estado) => {
        this.estadoActual.set(estado);
        if (estado.estado !== 'EN_PROCESO') {
          this.detenerPolling();
          this.finalizarCiclo(estado);
        }
      },
      error: (err) => {
        this.mostrarNotificacion('error', err?.error?.mensaje || 'No se pudo consultar el estado de la carga.');
      }
    });
  }

  private iniciarPolling(jobId: string): void {
    this.pollingId = setInterval(() => {
      this.csvService.consultarEstado(jobId).subscribe({
        next: (estado) => {
          this.estadoActual.set(estado);
          if (estado.estado !== 'EN_PROCESO') {
            this.detenerPolling();
            this.finalizarCiclo(estado);
          }
        },
        error: () => {
          this.detenerPolling();
        }
      });
    }, 250);
  }

  private detenerPolling(): void {
    if (this.pollingId !== null) {
      clearInterval(this.pollingId);
      this.pollingId = null;
    }
  }

  private finalizarCiclo(estado: EstadoImportacionCsv): void {
    this.cargarTablas();
    this.cargarHistorial();
    this.importacionFinalizada.emit();

    if (estado.estado === 'COMPLETADO') {
      this.mostrarNotificacion('exito', estado.mensaje);
    } else if (estado.estado === 'COMPLETADO_CON_ERRORES') {
      this.mostrarNotificacion('advertencia', estado.mensaje);
    } else if (estado.estado === 'ERROR') {
      this.mostrarNotificacion('error', estado.mensaje);
    }
  }

  limpiarSeleccion(): void {
    this.detenerPolling();
    this.archivoSeleccionado.set(null);
    this.nombreArchivo.set('');
    this.tamanoArchivoTexto.set('');
    this.cantidadRegistrosArchivo.set(0);
    this.estadoActual.set(null);
    this.notificacionTipo.set(null);
    this.notificacionMensaje.set(null);
    this.filtroTipoError.set('');
  }

  formatearTiempo(ms: number): string {
    if (ms < 1000) return `${ms} ms`;
    return `${(ms / 1000).toFixed(2)} s (${ms.toLocaleString('es-EC')} ms)`;
  }

  private formatearTamano(bytes: number): string {
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
  }

  private mostrarNotificacion(tipo: 'exito' | 'advertencia' | 'error', mensaje: string): void {
    this.notificacionTipo.set(tipo);
    this.notificacionMensaje.set(mensaje);
  }
}
