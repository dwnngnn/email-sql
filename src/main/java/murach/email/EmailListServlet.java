package murach.email;

import java.io.*;
import javax.servlet.*;
import javax.servlet.http.*;

import murach.business.User;
import murach.data.UserDB;
public class EmailListServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html; charset=UTF-8");

        String url = "/index.jsp";
        String action = request.getParameter("action");
        if (action == null) {
            action = "join";
        }
        if (action.equals("join")) {
            url = "/index.jsp";
        } else if (action.equals("add")) {
            String firstName = request.getParameter("firstName");
            String lastName = request.getParameter("lastName");
            String email = request.getParameter("email");

            firstName = (firstName == null) ? "" : firstName.trim();
            lastName = (lastName == null) ? "" : lastName.trim();
            email = (email == null) ? "" : email.trim().toLowerCase(java.util.Locale.ROOT);
            User user = new User(null, firstName, lastName, email);

            String duplicateMessage = "This email address already exists.<br>"
                    + "Please enter another email address.";
            String message;
            if (firstName.isEmpty() || lastName.isEmpty() || email.isEmpty()) {
                message = "Please fill out all three text boxes.";
                url = "/index.jsp";
            } else if (UserDB.emailExists(user.getEmail())) {
                message = duplicateMessage;
                url = "/index.jsp";
            } else {
                try {
                    UserDB.insert(user);
                    message = "";
                    url = "/thanks.jsp";
                } catch (Exception e) {
                    message = "Unable to save your information. Please try again later.";
                    url = "/index.jsp";
                }
            }

            request.setAttribute("user", user);
            request.setAttribute("message", message);
        }

        getServletContext()
                .getRequestDispatcher(url)
                .forward(request, response);
    }

    @Override
    protected void doGet(HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {
        getServletContext()
                .getRequestDispatcher("/index.jsp")
                .forward(request, response);
    }

}
