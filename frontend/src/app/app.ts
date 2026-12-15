import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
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
import { ConsultaService } from './services/consulta.service';
import { AuthService } from './services/auth.service';
import { RolUsuario, UsuarioSesion } from './models/auth.model';
import { ConsultaVeterinaria, ESPECIES_DISPONIBLES, EspecieOption } from './models/consulta.model';
import { BenchmarkComponent } from './benchmark/benchmark.component';
import { CsvImportComponent } from './csv-import/csv-import.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule, RouterOutlet, BenchmarkComponent, CsvImportComponent],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App implements OnInit {
  private readonly consultaService = inject(ConsultaService);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly fb = inject(NonNullableFormBuilder);

  especies = signal<EspecieOption[]>(
    ESPECIES_DISPONIBLES.map((nombre, index) => ({ id: index + 1, nombre, descripcion: '' }))
  );

  // Navegación de vistas (Reservas Coworking /reservas por defecto, Consultas base, Carga CSV y Benchmark)
  vistaActual = signal<'reservas' | 'consultas' | 'csv' | 'rendimiento'>('reservas');

  // Estado de Autenticación / Login / Registro / Roles
  estaAutenticado = signal<boolean>(false);
  modoRegistro = signal<boolean>(false);
  procesandoAuth = signal<boolean>(false);
  usuarioActual = signal<string>('');
  rolActual = signal<string>('');
  esAdmin = computed(() => this.rolActual().toUpperCase() === 'ADMIN');
  loginError = signal<string | null>(null);

  // Estado de datos
  consultas = signal<ConsultaVeterinaria[]>([]);
  cargando = signal<boolean>(false);
  mensajeExito = signal<string | null>(null);
  mensajeError = signal<string | null>(null);

  // Filtro
  filtroEspecie = signal<string>('');

  // Formularios Reactivos (Login, Registro y Consultas)
  readonly loginForm = this.fb.group({
    username: ['admin', [Validators.required, Validators.minLength(3), Validators.maxLength(50)]],
    password: ['', [Validators.required, Validators.minLength(4), Validators.maxLength(100)]]
  });

  readonly registroForm = this.fb.group({
    nombre: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(120)]],
    cedula: ['', [Validators.required, this.cedulaEcuatorianaValidator()]],
    username: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(50)]],
    rol: ['VETERINARIO' as RolUsuario, [Validators.required]],
    password: ['', [Validators.required, Validators.minLength(6), Validators.maxLength(100)]]
  });

  readonly consultaForm = this.fb.group({
    mascota: [
      '',
      [
        Validators.required,
        Validators.maxLength(60),
        Validators.pattern(/^[\p{L}0-9][\p{L}0-9 .'-]*$/u)
      ]
    ],
    dueno: [
      '',
      [
        Validators.required,
        Validators.minLength(2),
        Validators.maxLength(80),
        Validators.pattern(/^[\p{L}][\p{L} .'-]+$/u)
      ]
    ],
    especieId: [1, [Validators.required, Validators.min(1)]],
    motivo: ['', [Validators.required, Validators.minLength(5), Validators.maxLength(250)]]
  });

  idEditando = signal<number | null>(null);

  ngOnInit(): void {
    const initialPath = typeof window !== 'undefined' ? window.location.pathname : this.router.url;
    this.sincronizarVistaConRuta(initialPath);
    if (!initialPath.includes('/consultas') && !initialPath.includes('/rendimiento') && !initialPath.includes('/carga-csv') && !initialPath.includes('/reservas')) {
      void this.router.navigateByUrl('/reservas', { replaceUrl: true });
    }
    this.router.events
      .pipe(filter((e): e is NavigationEnd => e instanceof NavigationEnd))
      .subscribe((e) => this.sincronizarVistaConRuta(e.urlAfterRedirects));

    this.authService.sesion().subscribe({
      next: (usuario) => {
        this.aplicarSesion(usuario);
        this.cargarEspecies();
        this.cargarConsultas();
      },
      error: () => {
        this.authService.limpiarSesionLocal();
        this.estaAutenticado.set(false);
        this.usuarioActual.set('');
        this.rolActual.set('');
      }
    });
  }

  private sincronizarVistaConRuta(url: string): void {
    if (url.includes('/consultas')) {
      this.vistaActual.set('consultas');
    } else if (url.includes('/rendimiento')) {
      this.vistaActual.set('rendimiento');
    } else if (url.includes('/carga-csv')) {
      this.vistaActual.set('csv');
    } else {
      this.vistaActual.set('reservas');
    }
  }

  cambiarVista(vista: 'reservas' | 'consultas' | 'csv' | 'rendimiento'): void {
    if (vista === 'rendimiento' && !this.esAdmin()) {
      this.mensajeError.set('El Benchmark es exclusivo para el rol ADMIN.');
      return;
    }
    this.vistaActual.set(vista);
    if (vista === 'reservas') {
      void this.router.navigateByUrl('/reservas');
      return;
    }
    if (this.router.url.includes('/reservas')) {
      void this.router.navigateByUrl('/');
    }
    if (typeof window !== 'undefined') {
      const path = vista === 'rendimiento' ? '/rendimiento' : (vista === 'csv' ? '/carga-csv' : '/consultas');
      window.history.pushState({}, '', path);
    }
  }

  cambiarModoAuth(registro: boolean): void {
    this.modoRegistro.set(registro);
    this.loginError.set(null);
  }

  // Acciones de Login / Registro / Sesión
  iniciarSesion(): void {
    this.loginError.set(null);
    if (this.loginForm.invalid) {
      this.loginForm.markAllAsTouched();
      this.loginError.set('Por favor, revisa los campos del inicio de sesión.');
      return;
    }

    const raw = this.loginForm.getRawValue();
    const username = raw.username.trim();
    const password = raw.password;

    this.procesandoAuth.set(true);
    this.authService.login({ username, password }).subscribe({
      next: (usuario) => {
        this.procesandoAuth.set(false);
        this.aplicarSesion(usuario);
        this.loginForm.patchValue({ password: '' });
        this.cargarEspecies();
        this.cargarConsultas();
      },
      error: (err) => {
        this.procesandoAuth.set(false);
        this.aplicarErroresCampos(this.loginForm, err);
        if (err?.status === 0) {
          this.loginError.set('No se puede conectar al backend en localhost:8080.');
        } else {
          this.loginError.set(err?.error?.mensaje || 'Usuario o contraseña incorrectos.');
        }
      }
    });
  }

  registrarUsuario(): void {
    this.loginError.set(null);
    if (this.registroForm.invalid) {
      this.registroForm.markAllAsTouched();
      this.loginError.set('Corrige los errores marcados antes de crear la cuenta.');
      return;
    }

    const raw = this.registroForm.getRawValue();
    const nombre = raw.nombre.trim();
    const cedula = raw.cedula.trim();
    const username = raw.username.trim();
    const password = raw.password;
    const rol = raw.rol;

    this.procesandoAuth.set(true);
    this.authService.registrar({ nombre, cedula, username, password, rol }).subscribe({
      next: (usuario) => {
        this.procesandoAuth.set(false);
        this.aplicarSesion(usuario);
        this.registroForm.reset({
          nombre: '',
          cedula: '',
          username: '',
          rol: 'VETERINARIO',
          password: ''
        });
        this.modoRegistro.set(false);
        this.cargarEspecies();
        this.cargarConsultas();
      },
      error: (err) => {
        this.procesandoAuth.set(false);
        this.aplicarErroresCampos(this.registroForm, err);
        if (err?.status === 0) {
          this.loginError.set('No se puede conectar al backend en localhost:8080.');
        } else {
          this.loginError.set(err?.error?.mensaje || 'No se pudo registrar el usuario.');
        }
      }
    });
  }

  private aplicarSesion(usuario: UsuarioSesion): void {
    this.usuarioActual.set(usuario.nombre || usuario.username);
    this.rolActual.set((usuario.rol || 'VETERINARIO').toUpperCase());
    this.estaAutenticado.set(true);
    if (!this.esAdmin() && this.vistaActual() === 'rendimiento') {
      this.vistaActual.set('consultas');
    }
  }

  private cedulaEcuatorianaValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const valor = String(control.value ?? '').trim();
      if (!valor) {
        return null; // Validators.required se encarga de campo vacío
      }
      const resultado = this.validarCedulaEcuatoriana(valor);
      return resultado.valida ? null : { cedulaInvalida: resultado.mensaje };
    };
  }

  validarCedulaEcuatoriana(cedula: string): { valida: boolean; mensaje: string } {
    const limpia = (cedula || '').trim();
    if (!limpia) {
      return { valida: false, mensaje: 'La cédula ecuatoriana es obligatoria.' };
    }
    if (!/^\d{10}$/.test(limpia)) {
      return { valida: false, mensaje: 'Debe contener exactamente 10 dígitos numéricos.' };
    }
    if (/^(\d)\1{9}$/.test(limpia)) {
      return { valida: false, mensaje: 'La cédula ingresada no es válida.' };
    }

    const provincia = Number(limpia.substring(0, 2));
    if ((provincia < 1 || provincia > 24) && provincia !== 30) {
      return { valida: false, mensaje: 'Código de provincia inválido (debe ser 01-24 o 30).' };
    }

    const tercerDigito = Number(limpia.charAt(2));
    if (tercerDigito < 0 || tercerDigito > 5) {
      return { valida: false, mensaje: 'El tercer dígito debe ser menor a 6 para persona natural.' };
    }

    const coeficientes = [2, 1, 2, 1, 2, 1, 2, 1, 2];
    let suma = 0;
    for (let i = 0; i < coeficientes.length; i++) {
      let producto = Number(limpia.charAt(i)) * coeficientes[i];
      if (producto >= 10) {
        producto -= 9;
      }
      suma += producto;
    }

    const digitoEsperado = (10 - (suma % 10)) % 10;
    const digitoReal = Number(limpia.charAt(9));
    if (digitoEsperado !== digitoReal) {
      return { valida: false, mensaje: 'Dígito verificador incorrecto (Módulo 10).' };
    }

    return { valida: true, mensaje: 'Cédula ecuatoriana válida.' };
  }

  soloDigitosCedula(event: Event): void {
    const input = event.target as HTMLInputElement;
    const limpio = input.value.replace(/\D/g, '').slice(0, 10);
    input.value = limpio;
    this.registroForm.controls.cedula.setValue(limpio);
    this.registroForm.controls.cedula.markAsDirty();
  }

  cerrarSesion(): void {
    this.authService.cerrarSesion().subscribe({
      next: () => this.limpiarEstadoSesion(),
      error: () => this.limpiarEstadoSesion()
    });
  }

  private limpiarEstadoSesion(): void {
    this.usuarioActual.set('');
    this.rolActual.set('');
    this.estaAutenticado.set(false);
    this.loginForm.patchValue({ password: '' });
    this.loginError.set(null);
    this.consultas.set([]);
  }

  usarDemo(rol: RolUsuario = 'ADMIN'): void {
    if (rol === 'ADMIN') {
      this.loginForm.setValue({ username: 'admin', password: 'admin123' });
    } else {
      this.loginForm.setValue({ username: 'veterinario', password: 'vet123' });
    }
    this.iniciarSesion();
  }

  probarBloqueoEliminar(): void {
    this.limpiarMensajes();
    const idPrueba = this.consultas()[0]?.id ?? 1;
    this.consultaService.eliminar(idPrueba).subscribe({
      next: () => {
        this.mensajeExito.set('Eliminación permitida (rol ADMIN).');
        this.cargarConsultas();
      },
      error: (err) => {
        this.manejarError(err, `Respuesta del servidor (HTTP ${err?.status || 403}): acción denegada.`);
      }
    });
  }

  // Catálogo de especies desde PostgreSQL
  cargarEspecies(): void {
    if (!this.estaAutenticado()) return;
    this.consultaService.listarEspecies().subscribe({
      next: (lista) => {
        if (lista && lista.length > 0) {
          this.especies.set(lista);
          const actual = this.consultaForm.controls.especieId.value;
          if (!lista.some((e) => e.id === actual)) {
            this.consultaForm.controls.especieId.setValue(lista[0].id);
          }
        }
      },
      error: () => {
        // Conserva catálogo por defecto si falla temporalmente
      }
    });
  }

  // Operaciones de Consultas
  cargarConsultas(): void {
    if (!this.estaAutenticado()) return;

    this.cargando.set(true);
    this.limpiarMensajes();

    this.consultaService.listar(this.filtroEspecie()).subscribe({
      next: (data) => {
        this.consultas.set(data);
        this.cargando.set(false);
      },
      error: (err) => {
        this.cargando.set(false);
        this.manejarError(err, 'No se pudo conectar con el servidor.');
      }
    });
  }

  guardar(): void {
    this.limpiarMensajes();
    if (this.consultaForm.invalid) {
      this.consultaForm.markAllAsTouched();
      this.mensajeError.set('Por favor corrige los errores del formulario antes de guardar.');
      return;
    }

    const raw = this.consultaForm.getRawValue();
    const especieId = Number(raw.especieId);
    const especieObj = this.especies().find((e) => e.id === especieId);
    const payload: Omit<ConsultaVeterinaria, 'id'> = {
      mascota: raw.mascota.trim(),
      dueno: raw.dueno.trim(),
      especieId,
      especie: especieObj?.nombre ?? 'Perro',
      motivo: raw.motivo.trim()
    };

    const idActual = this.idEditando();

    if (idActual !== null) {
      this.cargando.set(true);
      this.consultaService.actualizar(idActual, payload).subscribe({
        next: (resp) => {
          this.mensajeExito.set(`Consulta #${resp.id} actualizada correctamente.`);
          this.cancelarEdicion();
          this.cargarConsultas();
        },
        error: (err) => {
          this.cargando.set(false);
          this.manejarError(err, 'Error al actualizar la consulta.', this.consultaForm);
        }
      });
    } else {
      this.cargando.set(true);
      this.consultaService.crear(payload).subscribe({
        next: (resp) => {
          this.mensajeExito.set(`Consulta para "${resp.mascota}" registrada con éxito (ID: ${resp.id}).`);
          this.cancelarEdicion();
          this.cargarConsultas();
        },
        error: (err) => {
          this.cargando.set(false);
          this.manejarError(err, 'Error al registrar la consulta.', this.consultaForm);
        }
      });
    }
  }

  iniciarEdicion(c: ConsultaVeterinaria): void {
    this.idEditando.set(c.id ?? null);
    const especieEncontrada = this.especies().find(
      (e) => e.id === c.especieId || e.nombre.toLowerCase() === (c.especie || '').toLowerCase()
    );
    this.consultaForm.reset({
      mascota: c.mascota,
      dueno: c.dueno,
      especieId: especieEncontrada?.id ?? this.especies()[0]?.id ?? 1,
      motivo: c.motivo
    });
    this.limpiarMensajes();
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  cancelarEdicion(): void {
    this.idEditando.set(null);
    this.consultaForm.reset({
      mascota: '',
      dueno: '',
      especieId: this.especies()[0]?.id ?? 1,
      motivo: ''
    });
  }

  eliminar(c: ConsultaVeterinaria): void {
    if (!c.id) return;
    const confirmacion = window.confirm(`¿Seguro que deseas eliminar la consulta de "${c.mascota}" (Dueño: ${c.dueno})?`);
    if (!confirmacion) return;

    this.limpiarMensajes();
    this.cargando.set(true);

    this.consultaService.eliminar(c.id).subscribe({
      next: () => {
        this.mensajeExito.set(`Consulta #${c.id} eliminada correctamente.`);
        if (this.idEditando() === c.id) {
          this.cancelarEdicion();
        }
        this.cargarConsultas();
      },
      error: (err) => {
        this.cargando.set(false);
        this.manejarError(err, 'Error al eliminar la consulta.');
      }
    });
  }

  filtrar(): void {
    this.cargarConsultas();
  }

  limpiarFiltro(): void {
    this.filtroEspecie.set('');
    this.cargarConsultas();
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
    if (errors['minlength']) {
      return `Debe tener al menos ${errors['minlength'].requiredLength} caracteres.`;
    }
    if (errors['maxlength']) {
      return `No debe superar ${errors['maxlength'].requiredLength} caracteres.`;
    }
    if (errors['min']) {
      return 'Selecciona una opción válida.';
    }
    if (errors['pattern']) {
      return campo === 'dueno'
        ? 'Solo se permiten letras, espacios y signos básicos (. \' -).'
        : 'El formato ingresado contiene caracteres no válidos.';
    }
    return 'Valor inválido.';
  }

  private aplicarErroresCampos(form: FormGroup, err: any): void {
    const campos = err?.error?.erroresCampos as Record<string, string> | undefined;
    if (!campos || typeof campos !== 'object') return;
    for (const [campo, mensaje] of Object.entries(campos)) {
      const targetName = campo === 'especie' && !form.get('especie') ? 'especieId' : campo;
      const ctrl = form.get(targetName);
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
      this.mensajeError.set(err.error.mensaje);
    } else if (err?.status === 0) {
      this.mensajeError.set('No se puede conectar al backend en localhost:8080. Verifica que Spring Boot esté corriendo.');
    } else {
      this.mensajeError.set(mensajePorDefecto);
    }
  }
}
