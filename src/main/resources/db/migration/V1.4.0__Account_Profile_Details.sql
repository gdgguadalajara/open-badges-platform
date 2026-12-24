-- Account profile details: company, job title, social links, and square avatar image
ALTER TABLE accounts
    ADD COLUMN company VARCHAR(120),
    ADD COLUMN job_title VARCHAR(120),
    ADD COLUMN website_url VARCHAR(255),
    ADD COLUMN github_url VARCHAR(255),
    ADD COLUMN gitlab_url VARCHAR(255),
    ADD COLUMN linkedin_url VARCHAR(255),
    ADD COLUMN stackoverflow_url VARCHAR(255),
    ADD COLUMN x_url VARCHAR(255),
    ADD COLUMN avatar_image_id UUID REFERENCES images(id) ON DELETE SET NULL;
