package jwium.lab5.messageboard.web.servlets;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import jwium.lab5.messageboard.web.exception.WrongIndexException;
import jwium.lab5.messageboard.web.model.Message;
import jwium.lab5.messageboard.web.model.MessageStatus;
import jwium.lab5.messageboard.web.model.MessagesManager;
import jakarta.servlet.http.Cookie;
import java.net.URLEncoder;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * Main web servlet handling message board actions, filtering, deletion,
 * cookie persistence for the last author, and HTML rendering.
 *
 * <p>Documentation documented with the help of AI (Model: Gemini).
 *
 * @author Rafal Lobaza
 * @version 1.0
 */
@WebServlet(urlPatterns = {"", "/MessageService"})
public class MessageServlet extends HttpServlet {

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
     * Processes GET (and delegated POST) requests for managing board description,
     * adding/deleting/filtering messages, reading/writing the last author cookie,
     * and rendering the message board page.
     *
     * @param request the HTTP request
     * @param response the HTTP response
     * @throws ServletException if a servlet error occurs
     * @throws IOException if an input or output error occurs
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html; charset=UTF-8");
        String action = request.getParameter("action");

        MessagesManager manager = getOrCreateManager(request);
        String statusMessage = null;
        
        // Read lastAuthor Cookie
        String cookieAuthor = null;
        Cookie[] cookies = request.getCookies();
        
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if ("lastAuthor".equals(cookie.getName())) {
                    cookieAuthor = URLDecoder.decode(cookie.getValue(), StandardCharsets.UTF_8);
                    break;
                }
            }
        }
        
        if (cookieAuthor != null && !cookieAuthor.isEmpty()) {
            manager.setLastUsedAuthor(cookieAuthor);
        }

        // 1. Save new message board's description
        String newDescription = request.getParameter("newDescription");
        if (newDescription != null) {
            manager.setDescription(newDescription);
        }

        // 2. Add new message
        if ("add".equals(action)) {
            String content = request.getParameter("content");
            String author = request.getParameter("author");

            String cleanContent = content == null ? "" : content.trim();
            String cleanAuthor = (author == null || author.trim().isEmpty()) ? manager.getLastUsedAuthor() : author.trim();

            if (!cleanContent.isEmpty()) {
                manager.addMessage(cleanContent, cleanAuthor);
                if (cleanAuthor != null && !cleanAuthor.isEmpty()) {
                    manager.setLastUsedAuthor(cleanAuthor);
                    
                    // Write lastAuthor Cookie
                    if(!cleanAuthor.equals("unknown_user")){
                        Cookie lastAuthorCookie = new Cookie("lastAuthor", URLEncoder.encode(cleanAuthor, StandardCharsets.UTF_8));
                        lastAuthorCookie.setMaxAge(7 * 24 * 60 * 60); // 7 dni
                        lastAuthorCookie.setHttpOnly(true);
                        String ctxPath = request.getContextPath();
                        lastAuthorCookie.setPath((ctxPath == null || ctxPath.isEmpty()) ? "/" : ctxPath);
                        response.addCookie(lastAuthorCookie);
                    }
                }
            } else {
                statusMessage = "Message content cannot be empty.";
            }
        }

        // 3. Delete message by index
        // Made with the help of AI (Model: Gemini).
        String deleteIndexParam = request.getParameter("deleteIndex");
        if (deleteIndexParam != null) {
            try {
                int indexToRemove = Integer.parseInt(deleteIndexParam);
                manager.removeMessage(indexToRemove);
            } catch (NumberFormatException ex) {
                statusMessage = "Invalid message index.";
            } catch (WrongIndexException ex) {
                statusMessage = ex.getMessage();
            }
        }

        // 4. Filter / stop filtering messages
        String activeFilter = (String) request.getSession().getAttribute("activeAuthorFilter");
        if ("filter".equals(action)) {
            String filterAuthor = request.getParameter("filterAuthor");
            activeFilter = filterAuthor == null ? "" : filterAuthor.trim();
            request.getSession().setAttribute("activeAuthorFilter", activeFilter);
            manager.filterMessagesByAuthor(activeFilter);
        } else if ("clearFilter".equals(action)) {
            activeFilter = null;
            request.getSession().removeAttribute("activeAuthorFilter");
            manager.stopFilteringMessages();
        }

        try (PrintWriter out = response.getWriter()) {
            out.println("<!DOCTYPE html>");
            out.println("<html>");
            out.println("<head>");
            out.println("<meta charset=\"UTF-8\">");
            out.println("<title>Message Board</title>");
            out.println("</head>");

            out.println("<body style=\"background-color: #0a192f; color: #ffffff;\">");

            // Header + description
            out.println("<header>");
            out.println("<h1>Message Board</h1>");
            out.println("<p>" + escapeHtml(manager.getDescription()) + "</p>");
            
            // Modify description
            boolean editingDescription = "true".equals(request.getParameter("editDesc"));
            if (editingDescription) {
                out.println("<form action=\"MessageService\" method=\"post\">");
                out.println("<input type=\"text\" name=\"newDescription\" value=\"" + escapeHtml(manager.getDescription()) + "\" size=\"60\">");
                out.println("<button type=\"submit\">Save</button>");
                out.println("<a href=\"MessageService\" style=\"color: #90caf9; margin-left: 8px;\">Cancel</a>");
                out.println("</form>");
            } else {
                out.println("<form action=\"MessageService\" method=\"get\">");
                out.println("<button type=\"submit\" name=\"editDesc\" value=\"true\">Modify</button>");
                out.println("</form>");
            }
            out.println("</header>");
            out.println("<hr>");

            if (statusMessage != null) {
                out.println("<p style=\"color: #ff8a80;\">" + escapeHtml(statusMessage) + "</p>");
            }

            // Add message form
            out.println("<h2>Add Message</h2>");
            out.println("<form action=\"MessageService\" method=\"post\">");
            out.println("<input type=\"hidden\" name=\"action\" value=\"add\">");
            out.println("<label>Author: <input type=\"text\" name=\"author\" value=\"" + escapeHtml(manager.getLastUsedAuthor()) + "\"></label><br><br>");
            out.println("<label>Message: <input type=\"text\" name=\"content\" size=\"50\" required></label><br><br>");
            out.println("<button type=\"submit\">Add Message</button>");
            out.println("</form>");
            out.println("<hr>");

            // filter message form
            // Made with the help of AI (Model: Gemini).
            out.println("<h2>Filter by Author</h2>");
            out.println("<form action=\"MessageService\" method=\"get\" style=\"display:inline;\">");
            out.println("<input type=\"hidden\" name=\"action\" value=\"filter\">");
            out.println("<input type=\"text\" name=\"filterAuthor\" value=\"" + escapeHtml(activeFilter == null ? "" : activeFilter) + "\" placeholder=\"Author name\">");
            out.println("<button type=\"submit\">Filter</button>");
            out.println("</form>");

            out.println("<form action=\"MessageService\" method=\"get\" style=\"display:inline; margin-left: 8px;\">");
            out.println("<input type=\"hidden\" name=\"action\" value=\"clearFilter\">");
            out.println("<button type=\"submit\">Show All</button>");
            out.println("</form>");
            
            out.println("<form action=\"AuthorsService\" method=\"get\" style=\"display:inline; margin-left: 8px;\">");
            out.println("<button type=\"submit\">List Authors</button>");
            out.println("</form>");
            out.println("<hr>");

            // All messages with delete option
            // Made with the help of AI (Model: Gemini).
            out.println("<h2>Messages</h2>");
            int visibleCount = 0;
            for (int i = 0; i < manager.getMessages().size(); i++) {
                Message msg = manager.getMessages().get(i);
                if (msg.getStatus() == MessageStatus.VISIBLE) {
                    visibleCount++;
                    out.println("<div style=\"margin-bottom: 8px;\">");
                    out.println("<span>" + escapeHtml(msg.toString()) + "</span> ");
                    out.println("<form action=\"MessageService\" method=\"post\" style=\"display:inline;\">");
                    out.println("<input type=\"hidden\" name=\"deleteIndex\" value=\"" + i + "\">");
                    out.println("<button type=\"submit\">Delete</button>");
                    out.println("</form>");
                    out.println("</div>");
                }
            }
            if (visibleCount == 0) {
                out.println("<p>No messages to display.</p>");
            }
            out.println("<hr>");

            out.println("</body>");
            out.println("</html>");
        }
    }
}