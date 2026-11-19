UPDATE users 
SET name = 'MD SADIQUE AMIN', 
    profile_picurl = 'https://res.cloudinary.com/dcnoffp8x/image/upload/v1789558435/entitykart/avatars/sadique_profile_pic.jpg' 
WHERE id = 1;

SELECT id, name, email, profile_picurl FROM users WHERE id = 1;
