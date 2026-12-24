import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  AbstractControl,
  FormGroup,
  FormsModule,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators
} from '@angular/forms';
import { AuthService } from '../services/auth.service';
import { HospedajeService } from '../services/hospedaje.service';
import { CanilOption, EstadoHospedaje, Hospedaje, HospedajePayload } from '../models/hospedaje.model';

@Component({
  selector: 'app-hospedajes',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './hospedajes.component.html',
  styleUrl: './hospedajes.component.css'
})
export class HospedajesComponent implements OnInit {
  private readonly hospedajeService = inject(HospedajeService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);

  esAdmin = this.authService.esAdmin;

  caniles = signal<CanilOption[]>([]);
  hospedajes = signal<Hospedaje[]>([]);
  cargando = signal<boolean>(false);
  mensajeExito = signal<string | null>(null);
  mensajeError = signal<string | null>(null);

  filtroCanilId = signal<number | null>(null);
  filtroEstado = signal<string>('');
  idEditando = signal<number | null>(null);

  readonly hoyIso = new Date().toISOString().slice(0, 10);

  readonly hospedajeForm = this.fb.group({
    codigo: [
      '',
      [
        Validators.required,
        Validators.maxLength(20),
        Validators.pattern(/^HSP-[0-9]{4}$/)
      ]
    ],
    mascota: [
      '',
      [
        Validators.required,
        Validators.minLength(2),
        Validators.maxLength(100),
        Validators.pattern(/^[\p{L}0-9][\p{L}0-9 .'-]+$/u)
      ]
    ],
    dueno: [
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
        Validators.pattern(/^[0-9]{10}$/),
        this.cedulaEcuatorianaValidator()
      ]
    ],
    fechaIngreso: [this.hoyIso, [Validators.required]],
    dias: [3, [Validators.required, Validators.min(1), Validators.max(30)]],
    valor: [45, [Validators.required, Validators.min(0)]],
    estado: ['ACTIVO' as EstadoHospedaje, [Validators.required, Validators.pattern(/^(ACTIVO|FINALIZADO)$/)]],
    canilId: [1, [Validators.required, Validators.min(1)]]
  });

  canilSeleccionado = computed(() => {
    const id = Number(this.hospedajeForm.controls.canilId.value);
    return this.caniles().find((c) => c.id === id) ?? null;
  });

  ngOnInit(): void {
    this.cargarCaniles();
    this.cargarHospedajes();
  }

  cargarCaniles(): void {
    this.hospedajeService.listarCaniles().subscribe({
      next: (lista) => {
        this.caniles.set(lista);
        const actual = this.hospedajeForm.controls.canilId.value;
        if (lista.length > 0 && !lista.some((c) => c.id === actual)) {
          this.hospedajeForm.controls.canilId.setValue(lista[0].id);
        }
      },
      error: (err) => {
        this.manejarError(err, 'No se pudo cargar el catálogo de caniles.');
      }
    });
  }

  cargarHospedajes(): void {
    this.cargando.set(true);
    this.hospedajeService.listar(this.filtroCanilId(), this.filtroEstado()).subscribe({
      next: (lista) => {
        this.hospedajes.set(lista);
        this.cargando.set(false);
      },
      error: (err) => {
        this.cargando.set(false);
        this.manejarError(err, 'No se pudieron cargar los hospedajes.');
      }
    });
  }

  recalcularValor(): void {
    const canil = this.canilSeleccionado();
    const dias = Number(this.hospedajeForm.controls.dias.value);
    if (canil && dias >= 1 && dias <= 30) {
      this.hospedajeForm.controls.valor.setValue(Number((canil.tarifaDia * dias).toFixed(2)));
    }
  }

  guardar(): void {
    this.limpiarMensajes();
    if (this.hospedajeForm.invalid) {
      this.hospedajeForm.markAllAsTouched();
      this.mensajeError.set('Por favor corrige los errores del formulario antes de guardar.');
      return;
    }

    const raw = this.hospedajeForm.getRawValue();
    const payload: HospedajePayload = {
      codigo: raw.codigo.trim().toUpperCase(),
      mascota: raw.mascota.trim(),
      dueno: raw.dueno.trim(),
      cedula: raw.cedula.trim(),
      fechaIngreso: raw.fechaIngreso,
      dias: Number(raw.dias),
      valor: Number(raw.valor),
      estado: raw.estado,
      canilId: Number(raw.canilId)
    };

    const idActual = this.idEditando();
    this.cargando.set(true);

    if (idActual !== null) {
      this.hospedajeService.actualizar(idActual, payload).subscribe({
        next: (resp) => {
          this.mensajeExito.set(`Hospedaje ${resp.codigo} (${resp.mascota}) actualizado correctamente.`);
          this.cancelarEdicion();
          this.cargarHospedajes();
        },
        error: (err) => {
          this.cargando.set(false);
          this.manejarError(err, 'No se pudo actualizar el hospedaje.', this.hospedajeForm);
        }
      });
    } else {
      this.hospedajeService.crear(payload).subscribe({
        next: (resp) => {
          this.mensajeExito.set(`Hospedaje ${resp.codigo} para ${resp.mascota} registrado con éxito (ID: ${resp.id}).`);
          this.cancelarEdicion();
          this.cargarHospedajes();
        },
        error: (err) => {
          this.cargando.set(false);
          this.manejarError(err, 'No se pudo registrar el hospedaje.', this.hospedajeForm);
        }
      });
    }
  }

  iniciarEdicion(h: Hospedaje): void {
    this.idEditando.set(h.id ?? null);
    this.hospedajeForm.reset({
      codigo: h.codigo,
      mascota: h.mascota,
      dueno: h.dueno,
      cedula: h.cedula,
      fechaIngreso: h.fechaIngreso,
      dias: h.dias,
      valor: Number(h.valor),
      estado: h.estado,
      canilId: h.canilId
    });
    this.limpiarMensajes();
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  cancelarEdicion(): void {
    this.idEditando.set(null);
    const primerCanil = this.caniles()[0];
    this.hospedajeForm.reset({
      codigo: '',
      mascota: '',
      dueno: '',
      cedula: '',
      fechaIngreso: this.hoyIso,
      dias: 3,
      valor: primerCanil ? Number((primerCanil.tarifaDia * 3).toFixed(2)) : 45,
      estado: 'ACTIVO',
      canilId: primerCanil?.id ?? 1
    });
  }

  eliminar(h: Hospedaje): void {
    if (!h.id) return;
    if (!window.confirm(`¿Seguro que deseas eliminar el hospedaje ${h.codigo} de ${h.mascota}?`)) {
      return;
    }
    this.limpiarMensajes();
    this.cargando.set(true);
    this.hospedajeService.eliminar(h.id).subscribe({
      next: () => {
        this.mensajeExito.set(`Hospedaje ${h.codigo} (#${h.id}) eliminado correctamente.`);
        if (this.idEditando() === h.id) {
          this.cancelarEdicion();
        }
        this.cargarHospedajes();
      },
      error: (err) => {
        this.cargando.set(false);
        this.manejarError(err, 'No se pudo eliminar el hospedaje.');
      }
    });
  }

  probarBloqueoEliminar(): void {
    this.limpiarMensajes();
    const idPrueba = this.hospedajes()[0]?.id ?? 1;
    this.hospedajeService.eliminar(idPrueba).subscribe({
      next: () => {
        this.mensajeExito.set('Eliminación permitida (rol ADMIN).');
        this.cargarHospedajes();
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
    this.hospedajeForm.controls.cedula.setValue(limpio);
    this.hospedajeForm.controls.cedula.markAsDirty();
  }

  limpiarFiltros(): void {
    this.filtroCanilId.set(null);
    this.filtroEstado.set('');
    this.cargarHospedajes();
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
    if (errors['cedulaInvalida']) return String(errors['cedulaInvalida']);
    if (errors['required']) return 'Este campo es obligatorio.';
    if (errors['minlength']) return `Debe tener al menos ${errors['minlength'].requiredLength} caracteres.`;
    if (errors['maxlength']) return `No debe superar ${errors['maxlength'].requiredLength} caracteres.`;
    if (errors['min']) {
      return campo === 'dias'
        ? 'El hospedaje debe ser de al menos 1 día.'
        : campo === 'valor'
          ? 'El valor no puede ser negativo.'
          : 'Selecciona un canil válido.';
    }
    if (errors['max']) {
      return campo === 'dias' ? 'El hospedaje no puede superar 30 días.' : 'Valor fuera de rango.';
    }
    if (errors['pattern']) {
      if (campo === 'codigo') return 'El código debe cumplir el formato HSP-0001.';
      if (campo === 'cedula') return 'La cédula debe tener exactamente 10 dígitos.';
      if (campo === 'dueno') return 'Solo se permiten letras, espacios y signos básicos (. \' -).';
      if (campo === 'mascota') return 'Solo se permiten letras, números, espacios y (. \' -).';
      return 'El formato ingresado no es válido.';
    }
    return 'Valor inválido.';
  }

  private cedulaEcuatorianaValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const cedula = String(control.value ?? '').trim();
      if (!cedula || !/^\d{10}$/.test(cedula)) return null;
      if (/^(\d)\1{9}$/.test(cedula)) {
        return { cedulaInvalida: 'La cédula ingresada no es válida.' };
      }
      const provincia = Number(cedula.substring(0, 2));
      if ((provincia < 1 || provincia > 24) && provincia !== 30) {
        return { cedulaInvalida: 'Código de provincia inválido (01-24 o 30).' };
      }
      const tercerDigito = Number(cedula.charAt(2));
      if (tercerDigito < 0 || tercerDigito > 5) {
        return { cedulaInvalida: 'El tercer dígito debe ser menor a 6 para persona natural.' };
      }
      const coef = [2, 1, 2, 1, 2, 1, 2, 1, 2];
      let suma = 0;
      for (let i = 0; i < coef.length; i++) {
        let p = Number(cedula.charAt(i)) * coef[i];
        if (p >= 10) p -= 9;
        suma += p;
      }
      const esperado = (10 - (suma % 10)) % 10;
      if (esperado !== Number(cedula.charAt(9))) {
        return { cedulaInvalida: 'Dígito verificador ecuatoriano incorrecto (Módulo 10).' };
      }
      return null;
    };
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
