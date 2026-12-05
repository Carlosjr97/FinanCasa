import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { Router } from '@angular/router';

import { Moeda } from '../../directives/moeda';
import { SimulacaoRequest, TipoRenda } from '../../models/simulacao';
import { SimulacaoService } from '../../services/simulacao.service';

const IDADE_MINIMA = 18;

// Data de hoje no fuso do navegador, no formato AAAA-MM-DD dos campos de data.
function hoje(): string {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

// Anos completos entre duas datas AAAA-MM-DD (o aniversário só conta no próprio dia).
function anosCompletos(nascimento: string, data: string): number {
  const [a1, m1, d1] = nascimento.split('-').map(Number);
  const [a2, m2, d2] = data.split('-').map(Number);
  return a2 - a1 - (m2 < m1 || (m2 === m1 && d2 < d1) ? 1 : 0);
}

// Confere, na data da contratação, a idade mínima do titular e do outro participante.
// O prazo em si (que depende do banco) é calculado no backend.
function idadesNaContratacao(form: AbstractControl): ValidationErrors | null {
  const { dataNascimento, dataNascimentoParticipante, dataContratacao } = form.value;
  if (!dataContratacao) return null;
  const erros: ValidationErrors = {};
  if (dataNascimento && anosCompletos(dataNascimento, dataContratacao) < IDADE_MINIMA) {
    erros['titularMenor'] = true;
  }
  if (dataNascimentoParticipante && anosCompletos(dataNascimentoParticipante, dataContratacao) < IDADE_MINIMA) {
    erros['participanteMenor'] = true;
  }
  return Object.keys(erros).length ? erros : null;
}

@Component({
  selector: 'app-identificacao',
  imports: [ReactiveFormsModule, Moeda],
  templateUrl: './identificacao.html',
  styleUrl: './identificacao.scss',
})
export class Identificacao {
  private readonly fb = inject(FormBuilder);
  private readonly service = inject(SimulacaoService);
  private readonly router = inject(Router);

  protected readonly hoje = hoje();

  protected readonly form = this.fb.group(
    {
      nome: ['', Validators.required],
      dataNascimento: ['', Validators.required],
      tipoRenda: ['PROPRIA' as TipoRenda, Validators.required],
      dataNascimentoParticipante: [''],
      renda: [null as number | null, [Validators.required, Validators.min(0.01)]],
      valorImovel: [null as number | null, [Validators.required, Validators.min(0.01)]],
      dataContratacao: [hoje(), Validators.required],
    },
    { validators: idadesNaContratacao },
  );

  // O outro participante só aparece com renda familiar.
  protected readonly rendaFamiliar = toSignal(this.form.controls.tipoRenda.valueChanges, {
    initialValue: this.form.controls.tipoRenda.value,
  });

  constructor() {
    // Voltando da tela de regras, repreenche o formulário com o que já foi informado.
    const dados = this.service.dados();
    if (dados) {
      this.form.patchValue({ ...dados, dataNascimentoParticipante: dados.dataNascimentoParticipante ?? '' });
    }
  }

  protected invalido(campo: keyof typeof this.form.controls): boolean {
    const controle = this.form.controls[campo];
    return controle.invalid && controle.touched;
  }

  // Erro de idade mínima (validação do formulário inteiro), mostrado depois que o campo foi tocado.
  protected menorDeIdade(erro: 'titularMenor' | 'participanteMenor'): boolean {
    const campo = erro === 'titularMenor' ? 'dataNascimento' : 'dataNascimentoParticipante';
    return this.form.hasError(erro) && this.form.controls[campo].touched;
  }

  protected enviar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const valores = this.form.getRawValue();
    const familiar = valores.tipoRenda === 'FAMILIAR';
    this.service.dados.set({
      ...valores,
      // Com renda própria não há outro participante, mesmo que o campo tenha sido preenchido antes.
      dataNascimentoParticipante: familiar && valores.dataNascimentoParticipante ? valores.dataNascimentoParticipante : null,
    } as SimulacaoRequest);
    this.router.navigate(['/modelo']);
  }
}
