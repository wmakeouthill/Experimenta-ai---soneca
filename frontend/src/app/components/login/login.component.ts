import { Component, inject, OnInit, PLATFORM_ID, signal } from '@angular/core';
import { CommonModule, isPlatformBrowser } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { escolherUnidadeInicial, UnidadeResumo, UnidadeService } from '../../services/unidade.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './login.component.html',
  styleUrl: './login.component.css'
})
export class LoginComponent implements OnInit {
  private readonly isBrowser = isPlatformBrowser(inject(PLATFORM_ID));
  private readonly authService = inject(AuthService);
  private readonly unidadeService = inject(UnidadeService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(FormBuilder);

  readonly form: FormGroup;
  readonly estaCarregando = signal(false);
  readonly erro = signal<string | null>(null);
  readonly unidades = signal<UnidadeResumo[]>([]);

  constructor() {
    this.form = this.fb.group({
      emailOuUsuario: ['', [Validators.required]],
      senha: ['', [Validators.required, Validators.minLength(6)]],
      unidadeId: ['']
    });

    if (this.authService.estaAutenticado()) {
      this.router.navigate(['/']);
    }
  }

  ngOnInit(): void {
    if (!this.isBrowser) return;

    const queryParams = this.route.snapshot.queryParams;
    const slugUrl = queryParams['unidade'] ||
      (queryParams['returnUrl'] ? this.router.parseUrl(queryParams['returnUrl']).queryParams['unidade'] : undefined);
    let slugUltima: string | null = null;
    try {
      slugUltima = localStorage.getItem('ultimaUnidade');
    } catch {
      // A seleção continua disponível quando o armazenamento está bloqueado.
    }

    this.unidadeService.listarAtivas().subscribe({
      next: unidades => {
        this.unidades.set(unidades);
        this.form.patchValue({ unidadeId: escolherUnidadeInicial(unidades, slugUrl, slugUltima)?.id ?? '' });
      },
      error: () => {}
    });
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.estaCarregando.set(true);
    this.erro.set(null);

    const credenciais = {
      emailOuUsuario: this.form.value.emailOuUsuario,
      senha: this.form.value.senha,
      ...(this.form.value.unidadeId ? { unidadeId: this.form.value.unidadeId } : {})
    };

    this.authService.login(credenciais).subscribe({
      next: response => {
        try {
          if (response.unidade?.slug) localStorage.setItem('ultimaUnidade', response.unidade.slug);
        } catch {
          // O login continua mesmo quando o armazenamento está bloqueado.
        }
        const returnUrl = this.route.snapshot.queryParams['returnUrl'] || '/';
        // navigateByUrl: returnUrl pode trazer query string, que navigate([...]) codificaria no path
        this.router.navigateByUrl(returnUrl);
      },
      error: (error) => {
        this.erro.set(error.error?.message || 'Erro ao fazer login. Verifique suas credenciais.');
        this.estaCarregando.set(false);
      }
    });
  }

  get emailOuUsuario() {
    return this.form.get('emailOuUsuario');
  }

  get senha() {
    return this.form.get('senha');
  }
}

