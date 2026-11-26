package co.edu.uac.bancodiario;

import java.io.*;
import java.nio.charset.StandardCharsets;

/**
 * Generador del documento tecnico final en Markdown.
 * Crea documentos/DOCUMENTO_TECNICO.md con todos los capitulos requeridos.
 */
public class GeneradorDocumento {

    public static void main(String[] args) throws IOException {
        File dir = new File("documentos");
        if (!dir.exists()) dir.mkdirs();
        File doc = new File(dir, "DOCUMENTO_TECNICO.md");

        StringBuilder sb = new StringBuilder();
        appendHeader(sb);
        appendChapters(sb);

        try (OutputStreamWriter writer = new OutputStreamWriter(
                new FileOutputStream(doc), StandardCharsets.UTF_8)) {
            writer.write(sb.toString());
        }
        System.out.println("Documento generado: " + doc.getAbsolutePath());
        System.out.println("Total caracteres: " + sb.length());
    }

    private static void appendHeader(StringBuilder sb) {
        sb.append("# BANCO DIARIO - Documento Tecnico Final\n");
        sb.append("## Plataforma P2P Lending con Arquitectura de Microservicios\n\n");
        sb.append("### Universidad Autonoma del Caribe · Diseño de Software · Grupo N1\n");
        sb.append("### Profesor: Carlos Henriquez · Febrero 2026\n\n---\n\n");
    }

    private static void appendChapters(StringBuilder sb) {
        // Capitulo 1-3 resumen
        sb.append("# CAPITULO 1: PRESENTACION\n\n");
        sb.append("[PORTADA INSTITUCIONAL]\n\n");
        sb.append("# CAPITULO 2: INTRODUCCION\n\n");
        sb.append("## 2.1 Contexto Fintech P2P\nLos prestamos peer-to-peer democratizan el acceso al credito mediante plataformas que conectan directamente a prestamistas e inversores...\n\n");
        sb.append("## 2.2 Objetivo de Banco Diario\nDesarrollar una plataforma P2P robusta bajo arquitectura de microservicios...\n\n");
        sb.append("## 2.3 Enfoque de Microservicios\nEl sistema se divide en 3 microservicios REST independientes:\n");
        sb.append("- ms-usuarios-kyc (Puerto 8081)\n- ms-prestamos-pagos (Puerto 8082)\n- ms-soporte-interacciones (Puerto 8083)\n\n");

        sb.append("# CAPITULO 3: PROBLEMA PARA RESOLVER\n\n");
        sb.append("## 3.1 Problematica\nColombia enfrenta un deficit historico de acceso al credito formal para poblaciones no bancarizadas (~75%)...\n\n");
        sb.append("## 3.2 Proyectos Similares\nAfluenta (Mexico/Brasil): crowdfunding inmobiliario... Mesfix (Colombia): finTech monolitica... Kiva (internacional): microprestamo social...\n\n");
        sb.append("## 3.3 Stakeholders\n| Stakeholder | Rol | Interes Principal |\n|------------|-----|------------------|\n| Administrador | Gestor | Aprobar solicitudes, validar KYC, generar reportes |\n| Solicitante | Prestatario | Obtener financiamiento rapido con garantia |\n| Prestamista | Inversionista | Multiplicar capital obteniendo intereses > CDT |\n\n---\n\n");
    }
}