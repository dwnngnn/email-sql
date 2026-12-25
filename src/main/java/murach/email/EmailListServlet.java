package murach.email;

import java.io.IOException;
import javax.mail.MessagingException;
import javax.mail.internet.*;
import javax.servlet.ServletException;
import javax.servlet.http.*;

import murach.business.User;
import murach.util.EmailUtilGmail;

public class EmailListServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html; charset=UTF-8");

        String url = "/index.jsp";
        String action = request.getParameter("action");
        if ("add".equals(action)) {
            String firstName = trimToEmpty(request.getParameter("firstName"));
            String lastName = trimToEmpty(request.getParameter("lastName"));
            String email = trimToEmpty(request.getParameter("email"))
                    .toLowerCase(java.util.Locale.ROOT);
            User user = new User(null, firstName, lastName, email);
            String message = "";

            if (firstName.isEmpty() || lastName.isEmpty() || email.isEmpty()) {
                message = "Please fill out all three text boxes.";
            } else if (!isValidEmail(email)) {
                message = "Please enter a valid email address.";
            } else {
                try {
                    url = "/thanks.jsp";

                    String subject = "Welcome to our email list!";
                    String body = "Dear " + firstName + ",\n\n"
                            + "Thank you for joining our email list. "
                            + "We'll make sure to send you announcements "
                            + "about new products and promotions.\n\n"
                            + "Have a great day and thanks again!\n";
                    try {
                        EmailUtilGmail.sendMail(email, null, subject, body, false);
                        request.setAttribute("emailStatus",
                                "Your confirmation email was sent successfully.");
                    } catch (MessagingException e) {
                        this.log("Confirmation email could not be sent.", e);
                        request.setAttribute("emailStatus",
                                "Your confirmation email could not be sent. Please check the mail server configuration and try again.");
                    }
                } catch (RuntimeException e) {
                    this.log("Unable to prepare confirmation email.", e);
                    message = "Unable to send your email. Please try again later.";
                }
            }

            request.setAttribute("user", user);
            request.setAttribute("message", message);
        }

        getServletContext()
                .getRequestDispatcher(url)
                .forward(request, response);
    }

    private static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private static boolean isValidEmail(String email) {
        try {
            InternetAddress address = new InternetAddress(email, true);
            address.validate();
            return true;
        } catch (AddressException e) {
            return false;
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        getServletContext()
                .getRequestDispatcher("/index.jsp")
                .forward(request, response);
    }
}
