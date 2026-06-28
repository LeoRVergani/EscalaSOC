package br.com.leorvergani.escalasoc.data.parser

/**
 * Dados fake de escala para Julho/2026.
 *
 * Propositalmente inclui:
 * - Vários tipos de turno
 * - Uma violação de 11h (dia 01 Noite → dia 02 Manhã)
 * - Uma sequência de 7 dias seguidos (regra 6x1) nos dias 07–13
 * - Dias de folga, férias e BH
 *
 * Substitua pelo JSON real quando integrar OneDrive/importação manual.
 */
const val FAKE_SCHEDULE_JSON = """
{
  "colaborador": "lvergani",
  "mes": 7,
  "ano": 2026,
  "geradoEm": "2026-06-24T21:00:00",
  "dias": [
    {
      "data": "2026-07-01",
      "status": "TRABALHA",
      "turno": "Noite",
      "inicio": "19:00",
      "fim": "01:00",
      "viraDia": true,
      "alertas": []
    },
    {
      "data": "2026-07-02",
      "status": "TRABALHA",
      "turno": "Manhã",
      "inicio": "07:00",
      "fim": "13:00",
      "viraDia": false,
      "alertas": ["Descanso menor que 11h (6h efetivo entre turnos)"]
    },
    {
      "data": "2026-07-03",
      "status": "FOLGA",
      "turno": "",
      "inicio": null,
      "fim": null,
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-04",
      "status": "FOLGA",
      "turno": "",
      "inicio": null,
      "fim": null,
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-05",
      "status": "TRABALHA",
      "turno": "Tarde",
      "inicio": "13:00",
      "fim": "19:00",
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-06",
      "status": "TRABALHA",
      "turno": "Noite",
      "inicio": "19:00",
      "fim": "01:00",
      "viraDia": true,
      "alertas": []
    },
    {
      "data": "2026-07-07",
      "status": "TRABALHA",
      "turno": "Madrugada",
      "inicio": "01:00",
      "fim": "07:00",
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-08",
      "status": "TRABALHA",
      "turno": "Manhã",
      "inicio": "07:00",
      "fim": "13:00",
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-09",
      "status": "TRABALHA",
      "turno": "Tarde",
      "inicio": "13:00",
      "fim": "19:00",
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-10",
      "status": "TRABALHA",
      "turno": "Noite",
      "inicio": "19:00",
      "fim": "01:00",
      "viraDia": true,
      "alertas": []
    },
    {
      "data": "2026-07-11",
      "status": "TRABALHA",
      "turno": "Manhã",
      "inicio": "07:00",
      "fim": "13:00",
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-12",
      "status": "TRABALHA",
      "turno": "Tarde",
      "inicio": "13:00",
      "fim": "19:00",
      "viraDia": false,
      "alertas": ["Regra 6x1: 7 dias seguidos trabalhados (07/07 a 13/07)"]
    },
    {
      "data": "2026-07-13",
      "status": "TRABALHA",
      "turno": "Noite",
      "inicio": "19:00",
      "fim": "01:00",
      "viraDia": true,
      "alertas": ["Regra 6x1: 7 dias seguidos trabalhados (07/07 a 13/07)"]
    },
    {
      "data": "2026-07-14",
      "status": "FOLGA",
      "turno": "",
      "inicio": null,
      "fim": null,
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-15",
      "status": "FOLGA",
      "turno": "",
      "inicio": null,
      "fim": null,
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-16",
      "status": "FERIAS",
      "turno": "",
      "inicio": null,
      "fim": null,
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-17",
      "status": "FERIAS",
      "turno": "",
      "inicio": null,
      "fim": null,
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-18",
      "status": "FERIAS",
      "turno": "",
      "inicio": null,
      "fim": null,
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-19",
      "status": "FERIAS",
      "turno": "",
      "inicio": null,
      "fim": null,
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-20",
      "status": "FERIAS",
      "turno": "",
      "inicio": null,
      "fim": null,
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-21",
      "status": "BH",
      "turno": "",
      "inicio": null,
      "fim": null,
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-22",
      "status": "TRABALHA",
      "turno": "Manhã",
      "inicio": "07:00",
      "fim": "13:00",
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-23",
      "status": "TRABALHA",
      "turno": "Tarde",
      "inicio": "13:00",
      "fim": "19:00",
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-24",
      "status": "FOLGA",
      "turno": "",
      "inicio": null,
      "fim": null,
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-25",
      "status": "TRABALHA",
      "turno": "Madrugada",
      "inicio": "01:00",
      "fim": "07:00",
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-26",
      "status": "TRABALHA",
      "turno": "Manhã",
      "inicio": "07:00",
      "fim": "13:00",
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-27",
      "status": "TRABALHA",
      "turno": "Tarde",
      "inicio": "13:00",
      "fim": "19:00",
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-28",
      "status": "FOLGA",
      "turno": "",
      "inicio": null,
      "fim": null,
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-29",
      "status": "TRABALHA",
      "turno": "Noite",
      "inicio": "19:00",
      "fim": "01:00",
      "viraDia": true,
      "alertas": []
    },
    {
      "data": "2026-07-30",
      "status": "TRABALHA",
      "turno": "Manhã",
      "inicio": "07:00",
      "fim": "13:00",
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-31",
      "status": "AFASTAMENTO",
      "turno": "",
      "inicio": null,
      "fim": null,
      "viraDia": false,
      "alertas": [],
      "observacao": "Atestado médico"
    }
  ]
}
"""
