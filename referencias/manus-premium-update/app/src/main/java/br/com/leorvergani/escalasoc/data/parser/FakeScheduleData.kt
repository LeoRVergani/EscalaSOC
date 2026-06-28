package br.com.leorvergani.escalasoc.data.parser

/**
 * Dados fake de escala para Julho/2026 alinhados com os Mockups Premium.
 */
const val FAKE_SCHEDULE_JSON = """
{
  "colaborador": "lvergani",
  "mes": 7,
  "ano": 2026,
  "geradoEm": "2026-06-28T10:00:00",
  "dias": [
    {
      "data": "2026-07-01",
      "status": "TRABALHA",
      "turno": "Noite",
      "inicio": "22:00",
      "fim": "06:00",
      "viraDia": true,
      "alertas": []
    },
    {
      "data": "2026-07-07",
      "status": "TRABALHA",
      "turno": "Manhã",
      "inicio": "06:00",
      "fim": "14:00",
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-08",
      "status": "TRABALHA",
      "turno": "Tarde",
      "inicio": "14:00",
      "fim": "22:00",
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-14",
      "status": "TRABALHA",
      "turno": "Tarde",
      "inicio": "14:00",
      "fim": "22:00",
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-15",
      "status": "TRABALHA",
      "turno": "Noite",
      "inicio": "22:00",
      "fim": "06:00",
      "viraDia": true,
      "alertas": []
    },
    {
      "data": "2026-07-19",
      "status": "FOLGA",
      "turno": "",
      "inicio": null,
      "fim": null,
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-20",
      "status": "TRABALHA",
      "turno": "Noite",
      "inicio": "22:00",
      "fim": "06:00",
      "viraDia": true,
      "alertas": []
    },
    {
      "data": "2026-07-22",
      "status": "TRABALHA",
      "turno": "Tarde",
      "inicio": "14:00",
      "fim": "22:00",
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-24",
      "status": "TRABALHA",
      "turno": "Manhã",
      "inicio": "06:00",
      "fim": "14:00",
      "viraDia": false,
      "alertas": []
    },
    {
      "data": "2026-07-27",
      "status": "TRABALHA",
      "turno": "Noite",
      "inicio": "22:00",
      "fim": "06:00",
      "viraDia": true,
      "alertas": []
    },
    {
      "data": "2026-07-31",
      "status": "TRABALHA",
      "turno": "Manhã",
      "inicio": "06:00",
      "fim": "14:00",
      "viraDia": false,
      "alertas": []
    }
  ]
}
"""
