package jwium.lab5.messageboard.web.servlets;

import java.io.IOException;
import java.io.PrintWriter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jwium.lab5.messageboard.web.model.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Web servlet displaying a list of unique message authors stored in the
 * session-scoped {@link MessagesManager}.
 *
 * <p>Documentation documented with the help of AI (Model: Gemini).
 *
 * @author Rafal Lobaza
 * @version 1.0
 */
@WebServlet(name = "AuthorsServlet", urlPatterns = {"/AuthorsService"})
public class AuthorsServlet extends HttpServlet {
    
    /**
     * Escapes special HTML characters in a string to prevent HTML injection and broken markup.
     *
     * @param text the raw text to escape
     * @return the HTML-escaped string, or an empty string if {@code text} is {@code null}
     */
    private String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    /**
     * Delegates HTTP POST requests to {@link #doGet(HttpServletRequest, HttpServletResponse)}.
     *
     * @param request the HTTP request
     * @param response the HTTP response
     * @throws ServletException if a servlet error occurs
     * @throws IOException if an input or output error occurs
     */
    // Made with the help of AI (Model: Gemini).
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        doGet(request, response);
    }
    
    /**
     * Retrieves the session-scoped {@link MessagesManager} or creates a new one if absent.
     *
     * @param request the HTTP request containing the current session
     * @return the active {@link MessagesManager} instance for the session
     */
    private MessagesManager getOrCreateManager(HttpServletRequest request) {
        HttpSession session = request.getSession();
        MessagesManager manager = (MessagesManager) session.getAttribute("messagesManager");
        if (manager == null) {
            manager = new MessagesManager();
            session.setAttribute("messagesManager", manager);
            manager.setDescription("A message board where you can post your own notes, share thoughts, and leave messages for others.");
        }
        return manager;
    }

    /**
     * Renders an HTML page listing unique authors extracted from messages in the session manager.
     *
     * @param request the HTTP request
     * @param response the HTTP response
     * @throws ServletException if a servlet error occurs
     * @throws IOException if an input or output error occurs
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("text/html;charset=UTF-8");
        
        MessagesManager manager = getOrCreateManager(request);
        
        try (PrintWriter out = response.getWriter()) {
            
            out.println("<!DOCTYPE html>");
            out.println("<html>");
            out.println("<head>");
            out.println("<title>Message Board</title>");
            out.println("</head>");
            
            out.println("<body style=\"background-color: #0a192f; color: #ffffff;\">");
            
            out.println("<h1>Authors</h1>");
            out.println("<hr>");
            
            // Collect unique authors from existing messages
            List<String> authors = new ArrayList<>();
            
            for(int i = 0; i < manager.getMessages().size(); i++){
                boolean added = false;
                for(int j = 0; j < authors.size(); j++){
                    if(authors.get(j).equals(manager.getMessages().get(i).getAuthor())){
                        added = true;
                        break;
                    }
                }
                    
                if(added == false){
                    authors.add(manager.getMessages().get(i).getAuthor());
                    out.println("<div style=\"margin-bottom: 8px;\">");
                    out.println("<span>" + escapeHtml(manager.getMessages().get(i).getAuthor()) + "</span> ");
                    out.println("</div>");
                }
            }
            
            if(authors.isEmpty())
            {
                out.println("<span>" + "No authors to display." + "</span> ");
            }
            
            out.println("<hr>");
            
            // Return navigation link to the main message board
            out.println("<form action=\"MessageService\" method=\"get\" style=\"display:inline; margin-left: 8px;\">");
            out.println("<a href=\"MessageService\" style=\"color: #90caf9; margin-left: 8px;\">Return</a>");
            out.println("</form>");
            
            out.println("</body>");
            out.println("</html>");
        }
    }
}
