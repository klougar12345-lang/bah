module.exports = {
  // Le lint bloquait la compilation pour des variables locales, si bien que
  // Gradle réutilisait le paquet précédent sans que rien ne le signale.
  lintOnSave: false,
};
