import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormGroup, FormsModule, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../services/auth.service';
import { PrestamoService } from '../services/prestamo.service';
import { EstadoPrestamo, LibroOption, Prestamo, PrestamoPayload } from '../models/prestamo.model';

@Component({
  selector: 'app-prestamos',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './prestamos.component.html',
  styleUrl: './prestamos.component.css'
})
export class PrestamosComponent implements OnInit {
  private readonly prestamoService = inject(PrestamoService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);

  esAdmin = this.authService.esAdmin;

  libros = signal<LibroOption[]>([]);
  prestamos = signal<Prestamo[]>([]);
  cargando = signal<boolean>(false);
  mensajeExito = signal<string | null>(null);
  mensajeError = signal<string | null>(null);

  filtroLibroId = signal<number | null>(null);
  filtroEstado = signal<string>('');
  idEditando = signal<number | null>(null);

  readonly hoyIso = new Date().toISOString().slice(0, 10);

  readonly prestamoForm = this.fb.group({
    codigo: [
      '',
      [
        Validators.required,
        Validators.maxLength(20),
        Validators.pattern(/^PRE-[0-9]{4}$/)
      ]
    ],
    lector: [
      '',
      [
        Validators.required,
        Validators.minLength(2),
        Validators.maxLength(100),
        Validators.pattern(/^[\p{L}][\p{L} .'-]+$/u)
      ]
    ],
    cedula: [
      '',
      [
        Validators.required,
        Validators.pattern(/^[0-9]{10}$/)
      ]
    ],
    fechaPrestamo: [this.hoyIso, [Validators.required]],
    dias: [7, [Validators.required, Validators.min(1), Validators.max(30)]],
    valor: [0, [Validators.required, Validators.min(0)]],
    estado: ['ACTIVO' as EstadoPrestamo, [Validators.required, Validators.pattern(/^(ACTIVO|DEVUELTO)$/)]],
    libroId: [1, [Validators.required, Validators.min(1)]]
  });

  libroSeleccionado = computed(() => {
    const id = Number(this.prestamoForm.controls.libroId.value);
    return this.libros().find((l) => l.id === id) ?? null;
  });

  ngOnInit(): void {
    this.cargarLibros();
    this.cargarPrestamos();
  }

  cargarLibros(): void {
    this.prestamoService.listarLibros().subscribe({
      next: (lista) => {
        this.libros.set(lista);
        const actual = this.prestamoForm.controls.libroId.value;
        if (lista.length > 0 && !lista.some((l) => l.id === actual)) {
          this.prestamoForm.controls.libroId.setValue(lista[0].id);
        }
      },
      error: (err) => {
        this.manejarError(err, 'No se pudo cargar el catálogo de libros.');
      }
    });
  }

  cargarPrestamos(): void {
    this.cargando.set(true);
    this.prestamoService.listar(this.filtroLibroId(), this.filtroEstado()).subscribe({
      next: (lista) => {
        this.prestamos.set(lista);
        this.cargando.set(false);
      },
      error: (err) => {
        this.cargando.set(false);
        this.manejarError(err, 'No se pudieron cargar los préstamos.');
      }
    });
  }

  guardar(): void {
    this.limpiarMensajes();
    if (this.prestamoForm.invalid) {
      this.prestamoForm.markAllAsTouched();
      this.mensajeError.set('Por favor corrige los errores del formulario antes de guardar.');
      return;
    }

    const raw = this.prestamoForm.getRawValue();
    const payload: PrestamoPayload = {
      codigo: raw.codigo.trim().toUpperCase(),
      lector: raw.lector.trim(),
      cedula: raw.cedula.trim(),
      fechaPrestamo: raw.fechaPrestamo,
      dias: Number(raw.dias),
      valor: Number(raw.valor),
      estado: raw.estado,
      libroId: Number(raw.libroId)
    };

    const idActual = this.idEditando();
    this.cargando.set(true);

    if (idActual !== null) {
      this.prestamoService.actualizar(idActual, payload).subscribe({
        next: (resp) => {
          this.mensajeExito.set(`Préstamo ${resp.codigo} (#${resp.id}) actualizado correctamente.`);
          this.cancelarEdicion();
          this.cargarPrestamos();
        },
        error: (err) => {
          this.cargando.set(false);
          this.manejarError(err, 'No se pudo actualizar el préstamo.', this.prestamoForm);
        }
      });
    } else {
      this.prestamoService.crear(payload).subscribe({
        next: (resp) => {
          this.mensajeExito.set(`Préstamo ${resp.codigo} registrado con éxito (ID: ${resp.id}).`);
          this.cancelarEdicion();
          this.cargarPrestamos();
        },
        error: (err) => {
          this.cargando.set(false);
          this.manejarError(err, 'No se pudo registrar el préstamo.', this.prestamoForm);
        }
      });
    }
  }

  iniciarEdicion(p: Prestamo): void {
    this.idEditando.set(p.id ?? null);
    this.prestamoForm.reset({
      codigo: p.codigo,
      lector: p.lector,
      cedula: p.cedula,
      fechaPrestamo: p.fechaPrestamo,
      dias: p.dias,
      valor: Number(p.valor),
      estado: p.estado,
      libroId: p.libroId
    });
    this.limpiarMensajes();
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  cancelarEdicion(): void {
    this.idEditando.set(null);
    this.prestamoForm.reset({
      codigo: '',
      lector: '',
      cedula: '',
      fechaPrestamo: this.hoyIso,
      dias: 7,
      valor: 0,
      estado: 'ACTIVO',
      libroId: this.libros()[0]?.id ?? 1
    });
  }

  eliminar(p: Prestamo): void {
    if (!p.id) return;
    if (!window.confirm(`¿Seguro que deseas eliminar el préstamo ${p.codigo} de ${p.lector}?`)) {
      return;
    }
    this.limpiarMensajes();
    this.cargando.set(true);
    this.prestamoService.eliminar(p.id).subscribe({
      next: () => {
        this.mensajeExito.set(`Préstamo ${p.codigo} (#${p.id}) eliminado correctamente.`);
        if (this.idEditando() === p.id) {
          this.cancelarEdicion();
        }
        this.cargarPrestamos();
      },
      error: (err) => {
        this.cargando.set(false);
        this.manejarError(err, 'No se pudo eliminar el préstamo.');
      }
    });
  }

  probarBloqueoEliminar(): void {
    this.limpiarMensajes();
    const idPrueba = this.prestamos()[0]?.id ?? 1;
    this.prestamoService.eliminar(idPrueba).subscribe({
      next: () => {
        this.mensajeExito.set('Eliminación permitida (rol ADMIN).');
        this.cargarPrestamos();
      },
      error: (err) => {
        this.manejarError(err, `Respuesta del servidor (HTTP ${err?.status || 403}): acción denegada.`);
      }
    });
  }

  soloDigitosCedula(event: Event): void {
    const input = event.target as HTMLInputElement;
    const limpio = input.value.replace(/\D/g, '').slice(0, 10);
    input.value = limpio;
    this.prestamoForm.controls.cedula.setValue(limpio);
    this.prestamoForm.controls.cedula.markAsDirty();
  }

  limpiarFiltros(): void {
    this.filtroLibroId.set(null);
    this.filtroEstado.set('');
    this.cargarPrestamos();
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
      return campo === 'dias'
        ? 'El préstamo debe ser de al menos 1 día.'
        : campo === 'valor'
          ? 'El valor no puede ser negativo.'
          : 'Selecciona una opción válida.';
    }
    if (errors['max']) {
      return campo === 'dias' ? 'El préstamo no puede superar 30 días.' : 'Valor fuera de rango.';
    }
    if (errors['pattern']) {
      if (campo === 'codigo') return 'El código debe cumplir el formato PRE-0001.';
      if (campo === 'cedula') return 'La cédula debe tener exactamente 10 dígitos.';
      if (campo === 'lector') return 'Solo se permiten letras, espacios y signos básicos (. \' -).';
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
