package pe.edu.utp.clinica.api.endpoints;

import jakarta.servlet.annotation.WebServlet;
import pe.edu.utp.clinica.servlet.MedicoHorariosServlet;

/** Entrada JSON del flujo de horarios; comparte permisos y operaciones con el portal. */
@WebServlet(name = "MedicoHorariosApiServlet", urlPatterns = "/api/v1/medico/horarios")
public final class MedicoHorariosApiServlet extends MedicoHorariosServlet {
}
