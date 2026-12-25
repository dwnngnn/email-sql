<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core"%>
<!DOCTYPE html>
<html>
<head>
    <meta charset="utf-8">
    <title>Murach's Java Servlets and JSP</title>
    <link rel="stylesheet" href="styles/main.css" type="text/css"/>
</head>
<body>
    <h1>Thanks for joining our email list</h1>

    <c:if test="${not empty emailStatus}">
        <p class="email-status"><c:out value="${emailStatus}"/></p>
    </c:if>

    <p>Here is the information that you entered:</p>

    <label>Email:</label>
    <span><c:out value="${user.email}"/></span><br>

    <label>First Name:</label>
    <span><c:out value="${user.firstName}"/></span><br>

    <label>Last Name:</label>
    <span><c:out value="${user.lastName}"/></span><br>

    <p>To enter another email address, click on the Back
    button in your browser or the Return button shown
    below.</p>

    <form action="emailList" method="post">
        <input type="hidden" name="action" value="join">
        <input type="submit" value="Return">
    </form>
</body>
</html>
