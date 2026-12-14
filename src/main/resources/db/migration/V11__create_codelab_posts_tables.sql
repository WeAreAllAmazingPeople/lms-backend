-- Discussion on a codelab within a class (CDD-2, see docs/domain-rules.md).
-- A post belongs to one class and one codelab; replies belong to a post.
-- Replies have no replies of their own: codelab_post_replies only references codelab_posts,
-- so a thread is at most one level deep by construction.

CREATE TABLE codelab_posts
(
    id             UUID PRIMARY KEY,
    class_group_id UUID                     NOT NULL,
    codelab_id     UUID                     NOT NULL,
    author_id      UUID                     NOT NULL,
    content        VARCHAR(1000)            NOT NULL,
    mood           VARCHAR(20),
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT fk_codelab_posts_class_groups FOREIGN KEY (class_group_id) REFERENCES class_groups (id),
    CONSTRAINT fk_codelab_posts_codelabs FOREIGN KEY (codelab_id) REFERENCES codelabs (id),
    CONSTRAINT fk_codelab_posts_users FOREIGN KEY (author_id) REFERENCES users (id)
);

-- Serves "all posts of codelab X in class Y, oldest first".
CREATE INDEX idx_codelab_posts_class_group_codelab ON codelab_posts (class_group_id, codelab_id, created_at);
CREATE INDEX idx_codelab_posts_codelab_id ON codelab_posts (codelab_id);
CREATE INDEX idx_codelab_posts_author_id ON codelab_posts (author_id);

CREATE TABLE codelab_post_replies
(
    id         UUID PRIMARY KEY,
    post_id    UUID                     NOT NULL,
    author_id  UUID                     NOT NULL,
    content    VARCHAR(1000)            NOT NULL,
    mood       VARCHAR(20),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT fk_codelab_post_replies_codelab_posts FOREIGN KEY (post_id) REFERENCES codelab_posts (id),
    CONSTRAINT fk_codelab_post_replies_users FOREIGN KEY (author_id) REFERENCES users (id)
);

-- Serves "all replies of post X, oldest first".
CREATE INDEX idx_codelab_post_replies_post_id ON codelab_post_replies (post_id, created_at);
CREATE INDEX idx_codelab_post_replies_author_id ON codelab_post_replies (author_id);
