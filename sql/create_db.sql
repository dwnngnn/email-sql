DROP TABLE IF EXISTS Users;
CREATE TABLE Users (
    UserID SERIAL PRIMARY KEY,
    Email VARCHAR(50) NOT NULL UNIQUE,
    FirstName VARCHAR(50),
    LastName VARCHAR(50)
);

INSERT INTO Users (Email, FirstName, LastName)
VALUES
    ('jsmith@gmail.com', 'John', 'Smith'),
    ('andi@murach.com', 'Andrea', 'Steelman'),
    ('joelmurach@yahoo.com', 'Joel', 'Murach');

SELECT * FROM Users;
