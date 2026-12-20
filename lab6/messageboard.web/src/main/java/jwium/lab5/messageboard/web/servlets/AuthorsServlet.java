package jwium.lab6.messageboard.web.servlets;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import jwium.lab6.messageboard.web.entities.AuthorEntity;
import jwium.lab6.messageboard.web.persistence.JpaBoardDao;

/**
 * Web servlet displaying a list of unique message authors stored in the database.
 *
 * @author Rafal Lobaza
 * @version 1.1
 */
@WebServlet(name = "AuthorsServlet", urlPatterns = {"/AuthorsService"})
public class AuthorsServlet extends HttpServlet {

    private final JpaBoardDao dao = new JpaBoardDao();

    private String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        doGet(request, response);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("text/html;charset=UTF-8");

        List<AuthorEntity> authors = dao.getAllAuthors();

        try (PrintWriter out = response.getWriter()) {
            out.println("<!DOCTYPE html>");
            out.println("<html>");
            out.println("<head>");
            out.println("<title>Message Board</title>");
            out.println("</head>");

            out.println("<body style=\"background-color: #0a192f; color: #ffffff;\">");

            out.println("<h1>Authors</h1>");
            out.println("<hr>");

            for (AuthorEntity author : authors) {
                out.println("<div style=\"margin-bottom: 8px;\">");
                out.println("<span>" + escapeHtml(author.getName()) + "</span> ");
                out.println("</div>");
            }

            if (authors.isEmpty()) {
                out.println("<span>No authors to display.</span> ");
            }

            out.println("<hr>");

            out.println("<form action=\"MessageService\" method=\"get\" style=\"display:inline; margin-left: 8px;\">");
            out.println("<a href=\"MessageService\" style=\"color: #90caf9; margin-left: 8px;\">Return</a>");
            out.println("</form>");

            out.println("</body>");
            out.println("</html>");
        }
    }
}