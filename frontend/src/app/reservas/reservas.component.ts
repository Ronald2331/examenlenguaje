import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormGroup, FormsModule, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../services/auth.service';
import { ReservaService } from '../services/reserva.service';
import { EstadoReserva, Reserva, ReservaPayload, SalaOption } from '../models/reserva.model';

@Component({
  selector: 'app-reservas',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './reservas.component.html',
  styleUrl: './reservas.component.css'
})
export class ReservasComponent implements OnInit {
  private readonly reservaService = inject(ReservaService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);

  esAdmin = this.authService.esAdmin;

  salas = signal<SalaOption[]>([]);
  reservas = signal<Reserva[]>([]);
  cargando = signal<boolean>(false);
  mensajeExito = signal<string | null>(null);
  mensajeError = signal<string | null>(null);

  filtroSalaId = signal<number | null>(null);
  filtroEstado = signal<string>('');
  idEditando = signal<number | null>(null);

  readonly hoyIso = new Date().toISOString().slice(0, 10);

  readonly reservaForm = this.fb.group({
    codigo: [
      '',
      [
        Validators.required,
        Validators.maxLength(20),
        Validators.pattern(/^RES-[0-9]{4}$/)
      ]
    ],
    responsable: [
      '',
      [
        Validators.required,
        Validators.minLength(2),
        Validators.maxLength(100),
        Validators.pattern(/^[\p{L}][\p{L} .'-]+$/u)
      ]
    ],
    fecha: [this.hoyIso, [Validators.required]],
    personas: [1, [Validators.required, Validators.min(1)]],
    valor: [0, [Validators.required, Validators.min(0)]],
    estado: ['CONFIRMADA' as EstadoReserva, [Validators.required, Validators.pattern(/^(CONFIRMADA|CANCELADA)$/)]],
    salaId: [1, [Validators.required, Validators.min(1)]]
  });

  salaSeleccionada = computed(() => {
    const id = Number(this.reservaForm.controls.salaId.value);
    return this.salas().find((s) => s.id === id) ?? null;
  });

  ngOnInit(): void {
    this.cargarSalas();
    this.cargarReservas();
  }

  cargarSalas(): void {
    this.reservaService.listarSalas().subscribe({
      next: (lista) => {
        this.salas.set(lista);
        const actual = this.reservaForm.controls.salaId.value;
        if (lista.length > 0 && !lista.some((s) => s.id === actual)) {
          this.reservaForm.controls.salaId.setValue(lista[0].id);
        }
      },
      error: (err) => {
        this.manejarError(err, 'No se pudo cargar el catálogo de salas.');
      }
    });
  }

  cargarReservas(): void {
    this.cargando.set(true);
    this.reservaService.listar(this.filtroSalaId(), this.filtroEstado()).subscribe({
      next: (lista) => {
        this.reservas.set(lista);
        this.cargando.set(false);
      },
      error: (err) => {
        this.cargando.set(false);
        this.manejarError(err, 'No se pudieron cargar las reservas de salas.');
      }
    });
  }

  guardar(): void {
    this.limpiarMensajes();
    if (this.reservaForm.invalid) {
      this.reservaForm.markAllAsTouched();
      this.mensajeError.set('Por favor corrige los errores del formulario antes de guardar.');
      return;
    }

    const raw = this.reservaForm.getRawValue();
    const payload: ReservaPayload = {
      codigo: raw.codigo.trim().toUpperCase(),
      responsable: raw.responsable.trim(),
      fecha: raw.fecha,
      personas: Number(raw.personas),
      valor: Number(raw.valor),
      estado: raw.estado,
      salaId: Number(raw.salaId)
    };

    const idActual = this.idEditando();
    this.cargando.set(true);

    if (idActual !== null) {
      this.reservaService.actualizar(idActual, payload).subscribe({
        next: (resp) => {
          this.mensajeExito.set(`Reserva ${resp.codigo} (#${resp.id}) actualizada correctamente.`);
          this.cancelarEdicion();
          this.cargarReservas();
        },
        error: (err) => {
          this.cargando.set(false);
          this.manejarError(err, 'No se pudo actualizar la reserva.', this.reservaForm);
        }
      });
    } else {
      this.reservaService.crear(payload).subscribe({
        next: (resp) => {
          this.mensajeExito.set(`Reserva ${resp.codigo} registrada con éxito (ID: ${resp.id}).`);
          this.cancelarEdicion();
          this.cargarReservas();
        },
        error: (err) => {
          this.cargando.set(false);
          this.manejarError(err, 'No se pudo registrar la reserva.', this.reservaForm);
        }
      });
    }
  }

  iniciarEdicion(r: Reserva): void {
    this.idEditando.set(r.id ?? null);
    this.reservaForm.reset({
      codigo: r.codigo,
      responsable: r.responsable,
      fecha: r.fecha,
      personas: r.personas,
      valor: Number(r.valor),
      estado: r.estado,
      salaId: r.salaId
    });
    this.limpiarMensajes();
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  cancelarEdicion(): void {
    this.idEditando.set(null);
    this.reservaForm.reset({
      codigo: '',
      responsable: '',
      fecha: this.hoyIso,
      personas: 1,
      valor: 0,
      estado: 'CONFIRMADA',
      salaId: this.salas()[0]?.id ?? 1
    });
  }

  eliminar(r: Reserva): void {
    if (!r.id) return;
    if (!window.confirm(`¿Seguro que deseas eliminar la reserva ${r.codigo} de ${r.responsable}?`)) {
      return;
    }
    this.limpiarMensajes();
    this.cargando.set(true);
    this.reservaService.eliminar(r.id).subscribe({
      next: () => {
        this.mensajeExito.set(`Reserva ${r.codigo} (#${r.id}) eliminada correctamente.`);
        if (this.idEditando() === r.id) {
          this.cancelarEdicion();
        }
        this.cargarReservas();
      },
      error: (err) => {
        this.cargando.set(false);
        this.manejarError(err, 'No se pudo eliminar la reserva.');
      }
    });
  }

  probarBloqueoEliminar(): void {
    this.limpiarMensajes();
    const idPrueba = this.reservas()[0]?.id ?? 1;
    this.reservaService.eliminar(idPrueba).subscribe({
      next: () => {
        this.mensajeExito.set('Eliminación permitida (rol ADMIN).');
        this.cargarReservas();
      },
      error: (err) => {
        this.manejarError(err, `Respuesta del servidor (HTTP ${err?.status || 403}): acción denegada.`);
      }
    });
  }

  limpiarFiltros(): void {
    this.filtroSalaId.set(null);
    this.filtroEstado.set('');
    this.cargarReservas();
  }

  tieneErrorCampo(form: FormGroup, campo: string): boolean {
    const ctrl = form.get(campo);
    return !!ctrl && ctrl.invalid && (ctrl.touched || ctrl.dirty);
  }

  obtenerErrorCampo(form: FormGroup, campo: string): string | null {
    const ctrl = form.get(campo);
    if (!ctrl || !ctrl.errors || (!ctrl.touched && !ctrl.dirty)) {
      return null;
    }
    const errors = ctrl.errors;
    if (errors['servidor']) return String(errors['servidor']);
    if (errors['required']) return 'Este campo es obligatorio.';
    if (errors['minlength']) return `Debe tener al menos ${errors['minlength'].requiredLength} caracteres.`;
    if (errors['maxlength']) return `No debe superar ${errors['maxlength'].requiredLength} caracteres.`;
    if (errors['min']) {
      return campo === 'personas'
        ? 'Debe ingresar al menos 1 persona.'
        : campo === 'valor'
          ? 'El valor no puede ser negativo.'
          : 'Selecciona una opción válida.';
    }
    if (errors['pattern']) {
      if (campo === 'codigo') return 'El código debe cumplir el formato RES-0001.';
      if (campo === 'responsable') return 'Solo se permiten letras, espacios y signos básicos (. \' -).';
      return 'El formato ingresado no es válido.';
    }
    return 'Valor inválido.';
  }

  private aplicarErroresCampos(form: FormGroup, err: any): void {
    const campos = err?.error?.erroresCampos as Record<string, string> | undefined;
    if (!campos || typeof campos !== 'object') return;
    for (const [campo, mensaje] of Object.entries(campos)) {
      const ctrl = form.get(campo);
      if (ctrl) {
        ctrl.setErrors({ ...(ctrl.errors ?? {}), servidor: mensaje });
        ctrl.markAsTouched();
      }
    }
  }

  private limpiarMensajes(): void {
    this.mensajeExito.set(null);
    this.mensajeError.set(null);
  }

  private manejarError(err: any, mensajePorDefecto: string, form?: FormGroup): void {
    if (form) {
      this.aplicarErroresCampos(form, err);
    }
    if (err?.error?.mensaje) {
      this.mensajeError.set(`HTTP ${err.status}: ${err.error.mensaje}`);
    } else if (err?.status === 0) {
      this.mensajeError.set('No se puede conectar al backend en localhost:8080.');
    } else {
      this.mensajeError.set(mensajePorDefecto);
    }
  }
}
