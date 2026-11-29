package pe.edu.utp.clinica.api.endpoints;

import jakarta.servlet.annotation.WebServlet;
import pe.edu.utp.clinica.servlet.AdmisionHorariosServlet;

/** Entrada JSON del flujo de horarios; comparte permisos y operaciones con el portal. */
@WebServlet(name = "AdmisionHorariosApiServlet", urlPatterns = "/api/v1/admision/horarios")
public final class AdmisionHorariosApiServlet extends AdmisionHorariosServlet {
}
