import fs from 'fs';
let code = fs.readFileSync('server.ts', 'utf8');

const replacement = `    const mapped = (data || []).map((c: any) => {
      const reactions = c.reactions || {};
      const reactionCounts: Record<string, number> = {};
      Object.values(reactions).forEach(rType => {
        reactionCounts[rType as string] = (reactionCounts[rType as string] || 0) + 1;
      });

      return {
        id: c.id,
        postId: c.post_id,
        userId: c.user_id,
        userFullName: c.author_name || 'Utilizador',
        userAvatar: c.author_avatar || '',
        text: c.text,
        createdAt: c.created_at,
        parentCommentId: c.parent_comment_id,
        isEdited: c.is_edited,
        reactions,
        reactionCounts,
        userReaction: req.user ? reactions[req.user.id] : undefined
      };
    });`;

const targetRegex = /const mapped = \(data \|\| \[\]\)\.map\(\(c: any\) => \(\{\s*id: c\.id,\s*postId: c\.post_id,\s*userId: c\.user_id,\s*userFullName: c\.author_name \|\| 'Utilizador',\s*userAvatar: c\.author_avatar \|\| '',\s*text: c\.text,\s*createdAt: c\.created_at,\s*parentCommentId: c\.parent_comment_id,\s*isEdited: c\.is_edited\s*\}\)\);/g;

if (targetRegex.test(code)) {
  code = code.replace(targetRegex, replacement);
  fs.writeFileSync('server.ts', code);
  console.log("Success with regex");
} else {
  console.log("Target not found");
}
