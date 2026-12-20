/* 知行软考学习与知识管理系统 V1.0  著作权人：邹军科  文件：password.js 功能：注册和改密共用口令校验 */
export function validatePassword(_rule, value, done) {
  const groups = [/\p{Lu}/u, /\p{Ll}/u, /\p{Nd}/u, /[^\p{Lu}\p{Ll}\p{Nd}\s]/u];
  if (!value || value.length < 10 || value.length > 50 || /\s/.test(value)
      || new TextEncoder().encode(value).length > 72) {
    return done(new Error("请输入10至50位密码，不含空白且不超过72字节"));
  }
  if (groups.filter(group => group.test(value)).length < 3) {
    return done(new Error("大写、小写、数字、其他字符至少包含三类"));
  }
  done();
}
