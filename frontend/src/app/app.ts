import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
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
import { AuthService } from './services/auth.service';
import { RolUsuario, UsuarioSesion } from './models/auth.model';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule, RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly fb = inject(NonNullableFormBuilder);

  estaAutenticado = signal<boolean>(false);
  modoRegistro = signal<boolean>(false);
  procesandoAuth = signal<boolean>(false);
  usuarioActual = signal<string>('');
  rolActual = signal<string>('');
  esAdmin = computed(() => this.rolActual().toUpperCase() === 'ADMIN');
  tokenJwt = this.authService.tokenJwt;
  jwtCopiado = signal<boolean>(false);
  loginError = signal<string | null>(null);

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

  ngOnInit(): void {
    this.authService.sesion().subscribe({
      next: (usuario) => this.aplicarSesion(usuario),
      error: () => {
        this.authService.limpiarSesionLocal();
        this.estaAutenticado.set(false);
        this.usuarioActual.set('');
        this.rolActual.set('');
      }
    });
  }

  cambiarModoAuth(registro: boolean): void {
    this.modoRegistro.set(registro);
    this.loginError.set(null);
  }

  iniciarSesion(): void {
    this.loginError.set(null);
    if (this.loginForm.invalid) {
      this.loginForm.markAllAsTouched();
      this.loginError.set('Por favor, revisa los campos del inicio de sesión.');
      return;
    }

    const raw = this.loginForm.getRawValue();
    this.procesandoAuth.set(true);
    this.authService.login({ username: raw.username.trim(), password: raw.password }).subscribe({
      next: (usuario) => {
        this.procesandoAuth.set(false);
        this.aplicarSesion(usuario);
        this.loginForm.patchValue({ password: '' });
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
    this.procesandoAuth.set(true);
    this.authService.registrar({
      nombre: raw.nombre.trim(),
      cedula: raw.cedula.trim(),
      username: raw.username.trim(),
      password: raw.password,
      rol: raw.rol
    }).subscribe({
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

  cerrarSesion(): void {
    this.authService.cerrarSesion().subscribe({
      next: () => this.limpiarEstadoSesion(),
      error: () => this.limpiarEstadoSesion()
    });
  }

  copiarJwt(): void {
    const token = this.tokenJwt();
    if (!token || typeof navigator === 'undefined' || !navigator.clipboard) {
      return;
    }
    void navigator.clipboard.writeText(token).then(() => {
      this.jwtCopiado.set(true);
      setTimeout(() => this.jwtCopiado.set(false), 2000);
    });
  }

  usarDemo(rol: RolUsuario = 'ADMIN'): void {
    if (rol === 'ADMIN') {
      this.loginForm.setValue({ username: 'admin', password: 'admin123' });
    } else {
      this.loginForm.setValue({ username: 'veterinario', password: 'vet123' });
    }
    this.iniciarSesion();
  }

  soloDigitosCedula(event: Event): void {
    const input = event.target as HTMLInputElement;
    const limpio = input.value.replace(/\D/g, '').slice(0, 10);
    input.value = limpio;
    this.registroForm.controls.cedula.setValue(limpio);
    this.registroForm.controls.cedula.markAsDirty();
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
      if (producto >= 10) producto -= 9;
      suma += producto;
    }
    const digitoEsperado = (10 - (suma % 10)) % 10;
    if (digitoEsperado !== Number(limpia.charAt(9))) {
      return { valida: false, mensaje: 'Dígito verificador incorrecto (Módulo 10).' };
    }
    return { valida: true, mensaje: 'Cédula ecuatoriana válida.' };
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
    return 'Valor inválido.';
  }

  private aplicarSesion(usuario: UsuarioSesion): void {
    const rolUpper = (usuario.rol || 'VETERINARIO').toUpperCase();
    let nombreVisible = usuario.nombre || usuario.username;
    if (/cl[ií]nica|veterinari|coworking|biblioteca/i.test(nombreVisible)) {
      nombreVisible = rolUpper === 'ADMIN' ? 'Administrador Guardería' : 'Operador Guardería';
    }
    this.usuarioActual.set(nombreVisible);
    this.rolActual.set(rolUpper);
    this.estaAutenticado.set(true);
  }

  private limpiarEstadoSesion(): void {
    this.usuarioActual.set('');
    this.rolActual.set('');
    this.estaAutenticado.set(false);
    this.loginForm.patchValue({ password: '' });
    this.loginError.set(null);
  }

  private cedulaEcuatorianaValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const valor = String(control.value ?? '').trim();
      if (!valor) return null;
      const resultado = this.validarCedulaEcuatoriana(valor);
      return resultado.valida ? null : { cedulaInvalida: resultado.mensaje };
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
}
