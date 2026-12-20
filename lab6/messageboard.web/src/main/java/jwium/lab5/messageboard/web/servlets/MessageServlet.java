package jwium.lab6.messageboard.web.servlets;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import jwium.lab6.messageboard.web.entities.MessageEntity;
import jwium.lab6.messageboard.web.persistence.JpaBoardDao;

/**
 * Main web servlet handling message board actions, filtering, deletion,
 * cookie persistence for the last author, and HTML rendering backed by JPA.
 *
 * @author Rafal Lobaza
 * @version 1.1
 */
@WebServlet(urlPatterns = {"", "/MessageService"})
public class MessageServlet extends HttpServlet {

    private static final String DEFAULT_DESCRIPTION =
            "A message board where you can post your own notes, share thoughts, and leave messages for others.";

    private static final DateTimeFormatter MESSAGE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final JpaBoardDao dao = new JpaBoardDao();

    private String getOrCreateDescription(HttpSession session) {
        String description = (String) session.getAttribute("boardDescription");
        if (description == null) {
            description = DEFAULT_DESCRIPTION;
            session.setAttribute("boardDescription", description);
        }
        return description;
    }

    private String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private String formatCreatedAt(Object createdAt) {
        if (createdAt == null) {
            return "";
        }
        if (createdAt instanceof LocalDateTime ldt) {
            return ldt.format(MESSAGE_TIME_FORMATTER);
        }
        if (createdAt instanceof Instant instant) {
            return instant.atZone(ZoneId.systemDefault()).format(MESSAGE_TIME_FORMATTER);
        }
        if (createdAt instanceof Date date) {
            return date.toInstant().atZone(ZoneId.systemDefault()).format(MESSAGE_TIME_FORMATTER);
        }
        return createdAt.toString();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        doGet(request, response);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html; charset=UTF-8");
        String action = request.getParameter("action");

        HttpSession session = request.getSession();
        String description = getOrCreateDescription(session);
        String lastUsedAuthor = (String) session.getAttribute("lastUsedAuthor");
        if (lastUsedAuthor == null || lastUsedAuthor.isBlank()) {
            lastUsedAuthor = "unknown_user";
        }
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
            lastUsedAuthor = cookieAuthor;
            session.setAttribute("lastUsedAuthor", lastUsedAuthor);
        }

        // 1. Save new message board's description
        String newDescription = request.getParameter("newDescription");
        if (newDescription != null) {
            description = newDescription;
            session.setAttribute("boardDescription", description);
        }

        // 2. Add new message
        if ("add".equals(action)) {
            String content = request.getParameter("content");
            String author = request.getParameter("author");

            String cleanContent = content == null ? "" : content.trim();
            String cleanAuthor = (author == null || author.trim().isEmpty()) ? lastUsedAuthor : author.trim();

            if (!cleanContent.isEmpty()) {
                dao.addMessage(cleanContent, cleanAuthor);
                lastUsedAuthor = cleanAuthor;
                session.setAttribute("lastUsedAuthor", lastUsedAuthor);

                if (!"unknown_user".equals(cleanAuthor)) {
                    Cookie lastAuthorCookie = new Cookie("lastAuthor", URLEncoder.encode(cleanAuthor, StandardCharsets.UTF_8));
                    lastAuthorCookie.setMaxAge(7 * 24 * 60 * 60);
                    lastAuthorCookie.setHttpOnly(true);
                    String ctxPath = request.getContextPath();
                    lastAuthorCookie.setPath((ctxPath == null || ctxPath.isEmpty()) ? "/" : ctxPath);
                    response.addCookie(lastAuthorCookie);
                }
            } else {
                statusMessage = "Message content cannot be empty.";
            }
        }

        // 3. Delete message by id (supports deleteId from v5 and id)
        String deleteIdParam = request.getParameter("deleteId");
        if (deleteIdParam == null || deleteIdParam.isBlank()) {
            deleteIdParam = request.getParameter("id");
        }
        if (deleteIdParam != null && !deleteIdParam.isBlank()) {
            try {
                long idToRemove = Long.parseLong(deleteIdParam.trim());
                dao.deleteMessage(idToRemove);
            } catch (NumberFormatException ex) {
                statusMessage = "Invalid message index.";
            } catch (RuntimeException ex) {
                statusMessage = ex.getMessage();
            }
        }

        // 4. Filter / stop filtering messages
        String activeFilter = (String) session.getAttribute("activeAuthorFilter");
        if ("filter".equals(action)) {
            String filterAuthor = request.getParameter("filterAuthor");
            activeFilter = filterAuthor == null ? "" : filterAuthor.trim();
            session.setAttribute("activeAuthorFilter", activeFilter);
        } else if ("clearFilter".equals(action)) {
            activeFilter = null;
            session.removeAttribute("activeAuthorFilter");
        }

        List<MessageEntity> messages = dao.getAllMessages();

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
            out.println("<p>" + escapeHtml(description) + "</p>");

            // Modify description
            boolean editingDescription = "true".equals(request.getParameter("editDesc"));
            if (editingDescription) {
                out.println("<form action=\"MessageService\" method=\"post\">");
                out.println("<input type=\"text\" name=\"newDescription\" value=\"" + escapeHtml(description) + "\" size=\"60\">");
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
            out.println("<label>Author: <input type=\"text\" name=\"author\" value=\"" + escapeHtml(lastUsedAuthor) + "\"></label><br><br>");
            out.println("<label>Message: <input type=\"text\" name=\"content\" size=\"50\" required></label><br><br>");
            out.println("<button type=\"submit\">Add Message</button>");
            out.println("</form>");
            out.println("<hr>");

            // Filter message form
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
            out.println("<h2>Messages</h2>");
            int visibleCount = 0;
            for (MessageEntity msg : messages) {
                String authorName = (msg.getAuthor() != null && msg.getAuthor().getName() != null)
                        ? msg.getAuthor().getName() : "unknown_user";
                if (activeFilter != null && !activeFilter.isBlank() && !authorName.contains(activeFilter)) {
                    continue;
                }
                visibleCount++;
                String formattedTime = formatCreatedAt(msg.getCreatedAt());
                String line = formattedTime.isEmpty()
                        ? authorName + ": " + msg.getContent()
                        : formattedTime + " - " + authorName + ": " + msg.getContent();
                out.println("<div style=\"margin-bottom: 8px;\">");
                out.println("<span>" + escapeHtml(line) + "</span> ");
                out.println("<form action=\"MessageService\" method=\"post\" style=\"display:inline;\">");
                out.println("<input type=\"hidden\" name=\"deleteId\" value=\"" + msg.getId() + "\">");
                out.println("<button type=\"submit\">Delete</button>");
                out.println("</form>");
                out.println("</div>");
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