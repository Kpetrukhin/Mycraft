/*
 * Lightweight CLDC 1.1 / Java 1.3 -> JavaScript compiler for MyCraft web preview.
 * Parses original ../src/*.java files directly in the browser (read-only).
 */
(function (global) {
  'use strict';

  var KEYWORDS = new Set([
    'public', 'private', 'protected', 'static', 'final', 'volatile', 'synchronized',
    'abstract', 'class', 'interface', 'extends', 'implements', 'import', 'package',
    'new', 'this', 'super', 'return', 'if', 'else', 'for', 'while', 'do', 'break',
    'continue', 'try', 'catch', 'finally', 'throw', 'throws', 'switch', 'case',
    'default', 'true', 'false', 'null', 'void', 'boolean', 'byte', 'short', 'char',
    'int', 'long', 'float', 'double', 'instanceof'
  ]);

  var PRIM_TYPES = new Set(['void', 'boolean', 'byte', 'short', 'char', 'int', 'long', 'float', 'double']);

  function tokenize(src) {
    var tokens = [];
    var i = 0;
    var n = src.length;
    var line = 1;

    while (i < n) {
      var ch = src[i];
      if (ch === ' ' || ch === '\t' || ch === '\r') { i++; continue; }
      if (ch === '\n') { i++; line++; continue; }

      // Line comment
      if (ch === '/' && src[i + 1] === '/') {
        while (i < n && src[i] !== '\n') i++;
        continue;
      }
      // Block comment
      if (ch === '/' && src[i + 1] === '*') {
        i += 2;
        while (i < n && !(src[i] === '*' && src[i + 1] === '/')) {
          if (src[i] === '\n') line++;
          i++;
        }
        i += 2;
        continue;
      }

      // String literal
      if (ch === '"') {
        var s = '';
        i++;
        while (i < n && src[i] !== '"') {
          if (src[i] === '\\') {
            i++;
            var e = src[i++];
            if (e === 'n') s += '\n';
            else if (e === 'r') s += '\r';
            else if (e === 't') s += '\t';
            else if (e === '\\') s += '\\';
            else if (e === '"') s += '"';
            else if (e === '\'') s += '\'';
            else s += e;
          } else {
            if (src[i] === '\n') line++;
            s += src[i++];
          }
        }
        i++;
        tokens.push({ type: 'str', val: s, line: line });
        continue;
      }

      // Char literal
      if (ch === '\'') {
        i++;
        var code;
        if (src[i] === '\\') {
          i++;
          var ce = src[i++];
          if (ce === 'n') code = 10;
          else if (ce === 'r') code = 13;
          else if (ce === 't') code = 9;
          else if (ce === '\\') code = 92;
          else if (ce === '\'') code = 39;
          else if (ce === '"') code = 34;
          else code = ce.charCodeAt(0);
        } else {
          code = src.charCodeAt(i++);
        }
        if (src[i] === '\'') i++;
        tokens.push({ type: 'char', val: code, line: line });
        continue;
      }

      // Number literal
      if ((ch >= '0' && ch <= '9') || (ch === '.' && src[i + 1] >= '0' && src[i + 1] <= '9')) {
        var start = i;
        var isHex = false;
        var isFloat = false;
        if (ch === '0' && (src[i + 1] === 'x' || src[i + 1] === 'X')) {
          isHex = true;
          i += 2;
          while (i < n && /[0-9a-fA-F]/.test(src[i])) i++;
        } else {
          while (i < n && src[i] >= '0' && src[i] <= '9') i++;
          if (src[i] === '.') {
            isFloat = true;
            i++;
            while (i < n && src[i] >= '0' && src[i] <= '9') i++;
          }
          if (src[i] === 'e' || src[i] === 'E') {
            isFloat = true;
            i++;
            if (src[i] === '+' || src[i] === '-') i++;
            while (i < n && src[i] >= '0' && src[i] <= '9') i++;
          }
        }
        var rawNum = src.slice(start, i);
        var suffix = '';
        if (src[i] === 'f' || src[i] === 'F' || src[i] === 'd' || src[i] === 'D' || src[i] === 'l' || src[i] === 'L') {
          suffix = src[i].toLowerCase();
          i++;
          if (suffix === 'f' || suffix === 'd') isFloat = true;
        }
        var numType = isFloat ? (suffix === 'd' ? 'double' : 'float') : (suffix === 'l' ? 'long' : 'int');
        var numVal;
        if (isHex) {
          numVal = parseInt(rawNum, 16) | 0; // Java 32-bit signed hex int literal (e.g. 0xFF000000 -> -16777216)
        } else {
          numVal = isFloat ? parseFloat(rawNum) : parseInt(rawNum, 10);
        }
        tokens.push({ type: 'num', val: numVal, raw: rawNum, numType: numType, isHex: isHex, line: line });
        continue;
      }

      // Identifier / keyword
      if ((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z') || ch === '_' || ch === '$') {
        var idStart = i;
        while (i < n && /[a-zA-Z0-9_$]/.test(src[i])) i++;
        var word = src.slice(idStart, i);
        tokens.push({ type: KEYWORDS.has(word) ? 'kw' : 'id', val: word, line: line });
        continue;
      }

      // Multi-character operators
      var tri = src.slice(i, i + 4);
      if (tri === '>>>=') { tokens.push({ type: 'op', val: tri, line: line }); i += 4; continue; }
      var three = src.slice(i, i + 3);
      if (three === '>>>' || three === '<<=' || three === '>>=') {
        tokens.push({ type: 'op', val: three, line: line }); i += 3; continue;
      }
      var two = src.slice(i, i + 2);
      if (two === '==' || two === '!=' || two === '<=' || two === '>=' ||
          two === '&&' || two === '||' || two === '++' || two === '--' ||
          two === '+=' || two === '-=' || two === '*=' || two === '/=' ||
          two === '%=' || two === '&=' || two === '|=' || two === '^=' ||
          two === '<<' || two === '>>') {
        tokens.push({ type: 'op', val: two, line: line }); i += 2; continue;
      }

      tokens.push({ type: 'op', val: ch, line: line });
      i++;
    }
    return tokens;
  }

  function Parser(tokens, fileName) {
    this.tokens = tokens;
    this.pos = 0;
    this.fileName = fileName;
  }
  Parser.prototype.peek = function (off) {
    return this.tokens[this.pos + (off || 0)] || { type: 'eof', val: '', line: -1 };
  };
  Parser.prototype.next = function () {
    return this.tokens[this.pos++] || { type: 'eof', val: '', line: -1 };
  };
  Parser.prototype.match = function (val) {
    var t = this.peek();
    if (t.val === val && t.type !== 'str' && t.type !== 'char') { this.pos++; return t; }
    return null;
  };
  Parser.prototype.expect = function (val) {
    var t = this.next();
    if (t.val !== val) {
      throw new Error(this.fileName + ':' + t.line + ': expected "' + val + '", got "' + t.val + '"');
    }
    return t;
  };
  Parser.prototype.isTypeStart = function () {
    var t = this.peek();
    return (t.type === 'kw' && PRIM_TYPES.has(t.val)) || t.type === 'id';
  };
  Parser.prototype.parseType = function () {
    var t = this.next();
    var base = t.val;
    var dims = 0;
    while (this.peek().val === '[' && this.peek(1).val === ']') {
      this.next(); this.next(); dims++;
    }
    return { base: base, dims: dims, raw: base + '[]'.repeat(dims) };
  };
  Parser.prototype.isCastAhead = function () {
    if (this.peek().val !== '(') return false;
    var saved = this.pos;
    this.next(); // (
    var t = this.peek();
    var ok = false;
    if ((t.type === 'kw' && PRIM_TYPES.has(t.val) && t.val !== 'void') || t.type === 'id') {
      var isPrim = (t.type === 'kw');
      this.next();
      while (this.peek().val === '[' && this.peek(1).val === ']') {
        this.next(); this.next();
      }
      if (this.peek().val === ')') {
        var after = this.peek(1);
        if (isPrim) {
          ok = true;
        } else if (after.type === 'id' || after.type === 'num' || after.type === 'str' ||
                   after.type === 'char' || after.val === '(' || after.val === 'new' ||
                   after.val === 'this' || after.val === 'null' || after.val === '!' ||
                   after.val === '~') {
          ok = true;
        }
      }
    }
    this.pos = saved;
    return ok;
  };
  Parser.prototype.isLocalVarDecl = function () {
    var saved = this.pos;
    if (this.peek().val === 'final') this.next();
    var t = this.peek();
    if (!((t.type === 'kw' && PRIM_TYPES.has(t.val) && t.val !== 'void') || t.type === 'id')) {
      this.pos = saved; return false;
    }
    this.next();
    while (this.peek().val === '[' && this.peek(1).val === ']') {
      this.next(); this.next();
    }
    var n = this.peek();
    this.pos = saved;
    return n.type === 'id';
  };

  Parser.prototype.parseCompilationUnit = function () {
    var classes = [];
    while (this.peek().type !== 'eof') {
      if (this.match('package') || this.match('import')) {
        while (this.peek().val !== ';' && this.peek().type !== 'eof') this.next();
        this.match(';');
        continue;
      }
      classes.push(this.parseClass());
    }
    return classes;
  };

  Parser.prototype.parseModifiers = function () {
    var mods = {};
    while (this.peek().type === 'kw' &&
           (this.peek().val === 'public' || this.peek().val === 'private' ||
            this.peek().val === 'protected' || this.peek().val === 'static' ||
            this.peek().val === 'final' || this.peek().val === 'volatile' ||
            this.peek().val === 'synchronized' || this.peek().val === 'abstract')) {
      mods[this.next().val] = true;
    }
    return mods;
  };

  Parser.prototype.parseClass = function () {
    var mods = this.parseModifiers();
    var kind = this.next().val; // class / interface
    var name = this.next().val;
    var superClass = null;
    var interfaces = [];
    if (this.match('extends')) superClass = this.next().val;
    if (this.match('implements')) {
      interfaces.push(this.next().val);
      while (this.match(',')) interfaces.push(this.next().val);
    }
    this.expect('{');
    var cls = {
      kind: kind,
      name: name,
      superClass: superClass,
      interfaces: interfaces,
      mods: mods,
      fields: [],
      methods: [],
      ctors: []
    };
    while (!this.match('}') && this.peek().type !== 'eof') {
      var mMods = this.parseModifiers();
      // Constructor: ClassName(...)
      if (this.peek().type === 'id' && this.peek().val === name && this.peek(1).val === '(') {
        this.next();
        var cParams = this.parseParams();
        var cBody = this.parseBlock();
        cls.ctors.push({ mods: mMods, params: cParams, body: cBody });
        continue;
      }
      var fType = this.parseType();
      var memberName = this.next().val;
      if (this.peek().val === '(') {
        var params = this.parseParams();
        if (this.match('throws')) {
          while (this.peek().val !== '{' && this.peek().val !== ';') this.next();
        }
        var body = this.match(';') ? null : this.parseBlock();
        cls.methods.push({ mods: mMods, retType: fType, name: memberName, params: params, body: body });
      } else {
        // Field(s)
        var vars = [];
        var extraDims = 0;
        while (this.peek().val === '[' && this.peek(1).val === ']') { this.next(); this.next(); extraDims++; }
        var init = this.match('=') ? this.parseInitOrExpr() : null;
        vars.push({ name: memberName, extraDims: extraDims, init: init });
        while (this.match(',')) {
          var vName = this.next().val;
          var eDims = 0;
          while (this.peek().val === '[' && this.peek(1).val === ']') { this.next(); this.next(); eDims++; }
          var vInit = this.match('=') ? this.parseInitOrExpr() : null;
          vars.push({ name: vName, extraDims: eDims, init: vInit });
        }
        this.expect(';');
        for (var vi = 0; vi < vars.length; vi++) {
          var vt = { base: fType.base, dims: fType.dims + vars[vi].extraDims, raw: fType.base + '[]'.repeat(fType.dims + vars[vi].extraDims) };
          cls.fields.push({ mods: mMods, type: vt, name: vars[vi].name, init: vars[vi].init });
        }
      }
    }
    return cls;
  };

  Parser.prototype.parseParams = function () {
    this.expect('(');
    var params = [];
    while (!this.match(')') && this.peek().type !== 'eof') {
      this.match('final');
      var pt = this.parseType();
      var pn = this.next().val;
      while (this.peek().val === '[' && this.peek(1).val === ']') { this.next(); this.next(); pt.dims++; pt.raw += '[]'; }
      params.push({ type: pt, name: pn });
      this.match(',');
    }
    return params;
  };

  Parser.prototype.parseInitOrExpr = function () {
    if (this.peek().val === '{') {
      this.next();
      var items = [];
      while (!this.match('}') && this.peek().type !== 'eof') {
        items.push(this.parseInitOrExpr());
        this.match(',');
      }
      return { kind: 'arrInit', items: items };
    }
    return this.parseExpr();
  };

  Parser.prototype.parseBlock = function () {
    this.expect('{');
    var stmts = [];
    while (!this.match('}') && this.peek().type !== 'eof') {
      stmts.push(this.parseStmt());
    }
    return { kind: 'block', stmts: stmts };
  };

  Parser.prototype.parseStmt = function () {
    var t = this.peek();
    if (t.val === '{') return this.parseBlock();
    if (t.val === ';') { this.next(); return { kind: 'empty' }; }
    if (t.val === 'if') {
      this.next(); this.expect('(');
      var cond = this.parseExpr();
      this.expect(')');
      var thenS = this.parseStmt();
      var elseS = this.match('else') ? this.parseStmt() : null;
      return { kind: 'if', cond: cond, thenS: thenS, elseS: elseS };
    }
    if (t.val === 'while') {
      this.next(); this.expect('(');
      var wc = this.parseExpr();
      this.expect(')');
      return { kind: 'while', cond: wc, body: this.parseStmt() };
    }
    if (t.val === 'for') {
      this.next(); this.expect('(');
      var init = null;
      if (!this.match(';')) {
        if (this.isLocalVarDecl()) {
          init = this.parseVarDeclNoSemi();
        } else {
          init = { kind: 'exprList', list: this.parseExprList() };
        }
        this.expect(';');
      }
      var fc = null;
      if (!this.match(';')) { fc = this.parseExpr(); this.expect(';'); }
      var upd = null;
      if (!this.match(')')) { upd = this.parseExprList(); this.expect(')'); }
      return { kind: 'for', init: init, cond: fc, upd: upd, body: this.parseStmt() };
    }
    if (t.val === 'return') {
      this.next();
      var rv = this.match(';') ? null : (function (p) { var e = p.parseExpr(); p.expect(';'); return e; })(this);
      return { kind: 'return', expr: rv };
    }
    if (t.val === 'break') { this.next(); this.expect(';'); return { kind: 'break' }; }
    if (t.val === 'continue') { this.next(); this.expect(';'); return { kind: 'continue' }; }
    if (t.val === 'try') {
      this.next();
      var tb = this.parseBlock();
      var catches = [];
      while (this.match('catch')) {
        this.expect('(');
        var ct = this.parseType();
        var cn = this.next().val;
        this.expect(')');
        catches.push({ type: ct, name: cn, body: this.parseBlock() });
      }
      var fin = this.match('finally') ? this.parseBlock() : null;
      return { kind: 'try', body: tb, catches: catches, fin: fin };
    }
    if (t.val === 'switch') {
      this.next(); this.expect('(');
      var swExpr = this.parseExpr();
      this.expect(')');
      this.expect('{');
      var cases = [];
      while (!this.match('}') && this.peek().type !== 'eof') {
        if (this.match('case')) {
          var cExpr = this.parseExpr();
          this.expect(':');
          var cStmts = [];
          while (this.peek().val !== 'case' && this.peek().val !== 'default' && this.peek().val !== '}' && this.peek().type !== 'eof') {
            cStmts.push(this.parseStmt());
          }
          cases.push({ test: cExpr, stmts: cStmts });
        } else if (this.match('default')) {
          this.expect(':');
          var dStmts = [];
          while (this.peek().val !== 'case' && this.peek().val !== 'default' && this.peek().val !== '}' && this.peek().type !== 'eof') {
            dStmts.push(this.parseStmt());
          }
          cases.push({ test: null, stmts: dStmts });
        } else {
          break;
        }
      }
      return { kind: 'switch', expr: swExpr, cases: cases };
    }
    if (t.val === 'synchronized' && this.peek(1).val === '(') {
      this.next(); this.expect('(');
      var lockExpr = this.parseExpr();
      this.expect(')');
      return { kind: 'synchronized', lock: lockExpr, body: this.parseBlock() };
    }
    if (t.val === 'throw') {
      this.next();
      var te = this.parseExpr();
      this.expect(';');
      return { kind: 'throw', expr: te };
    }
    if (this.isLocalVarDecl()) {
      var vd = this.parseVarDeclNoSemi();
      this.expect(';');
      return vd;
    }
    var ex = this.parseExpr();
    this.expect(';');
    return { kind: 'expr', expr: ex };
  };

  Parser.prototype.parseVarDeclNoSemi = function () {
    this.match('final');
    var vType = this.parseType();
    var vars = [];
    do {
      var vn = this.next().val;
      var eDims = 0;
      while (this.peek().val === '[' && this.peek(1).val === ']') { this.next(); this.next(); eDims++; }
      var vi = this.match('=') ? this.parseInitOrExpr() : null;
      vars.push({ name: vn, type: { base: vType.base, dims: vType.dims + eDims, raw: vType.base + '[]'.repeat(vType.dims + eDims) }, init: vi });
    } while (this.match(','));
    return { kind: 'varDecl', vars: vars };
  };

  Parser.prototype.parseExprList = function () {
    var list = [this.parseExpr()];
    while (this.match(',')) list.push(this.parseExpr());
    return list;
  };

  Parser.prototype.parseExpr = function () { return this.parseAssign(); };

  Parser.prototype.parseAssign = function () {
    var left = this.parseTernary();
    var op = this.peek().val;
    if (op === '=' || op === '+=' || op === '-=' || op === '*=' || op === '/=' ||
        op === '%=' || op === '&=' || op === '|=' || op === '^=' || op === '<<=' ||
        op === '>>=' || op === '>>>=') {
      this.next();
      return { kind: 'assign', op: op, left: left, right: this.parseAssign() };
    }
    return left;
  };

  Parser.prototype.parseTernary = function () {
    var cond = this.parseBin(0);
    if (this.match('?')) {
      var thenE = this.parseExpr();
      this.expect(':');
      var elseE = this.parseTernary();
      return { kind: 'ternary', cond: cond, thenE: thenE, elseE: elseE };
    }
    return cond;
  };

  var PREC = [
    ['||'],
    ['&&'],
    ['|'],
    ['^'],
    ['&'],
    ['==', '!='],
    ['<', '>', '<=', '>=', 'instanceof'],
    ['<<', '>>', '>>>'],
    ['+', '-'],
    ['*', '/', '%']
  ];

  Parser.prototype.parseBin = function (lvl) {
    if (lvl >= PREC.length) return this.parseUnary();
    var left = this.parseBin(lvl + 1);
    while (PREC[lvl].indexOf(this.peek().val) !== -1) {
      var op = this.next().val;
      var right = this.parseBin(lvl + 1);
      left = { kind: 'bin', op: op, left: left, right: right };
    }
    return left;
  };

  Parser.prototype.parseUnary = function () {
    var t = this.peek();
    if (t.val === '!' || t.val === '~' || t.val === '-' || t.val === '+' || t.val === '++' || t.val === '--') {
      this.next();
      return { kind: 'unary', op: t.val, expr: this.parseUnary() };
    }
    if (this.isCastAhead()) {
      this.next(); // (
      var ct = this.parseType();
      this.expect(')');
      return { kind: 'cast', type: ct, expr: this.parseUnary() };
    }
    return this.parsePostfix();
  };

  Parser.prototype.parsePostfix = function () {
    var node = this.parsePrimary();
    while (true) {
      if (this.match('.')) {
        var name = this.next().val;
        if (this.peek().val === '(') {
          node = { kind: 'call', callee: { kind: 'member', obj: node, name: name }, args: this.parseArgs() };
        } else {
          node = { kind: 'member', obj: node, name: name };
        }
      } else if (this.match('[')) {
        var idx = this.parseExpr();
        this.expect(']');
        node = { kind: 'index', obj: node, idx: idx };
      } else if (this.peek().val === '++' || this.peek().val === '--') {
        node = { kind: 'post', op: this.next().val, expr: node };
      } else {
        break;
      }
    }
    return node;
  };

  Parser.prototype.parseArgs = function () {
    this.expect('(');
    var args = [];
    while (!this.match(')') && this.peek().type !== 'eof') {
      args.push(this.parseExpr());
      this.match(',');
    }
    return args;
  };

  Parser.prototype.parsePrimary = function () {
    var t = this.next();
    if (t.type === 'num') return { kind: 'num', val: t.val, numType: t.numType };
    if (t.type === 'str') return { kind: 'str', val: t.val };
    if (t.type === 'char') return { kind: 'char', val: t.val };
    if (t.val === 'true') return { kind: 'bool', val: true };
    if (t.val === 'false') return { kind: 'bool', val: false };
    if (t.val === 'null') return { kind: 'null' };
    if (t.val === 'this') return { kind: 'this' };
    if (t.val === '(') {
      var e = this.parseExpr();
      this.expect(')');
      return { kind: 'paren', expr: e };
    }
    if (t.val === 'new') {
      var bt = this.next().val;
      if (this.peek().val === '[') {
        var dims = [];
        while (this.match('[')) {
          if (this.match(']')) dims.push(null);
          else { dims.push(this.parseExpr()); this.expect(']'); }
        }
        if (this.peek().val === '{') {
          var init = this.parseInitOrExpr();
          return { kind: 'newArrInit', base: bt, dims: dims.length, init: init };
        }
        return { kind: 'newArr', base: bt, dims: dims };
      }
      return { kind: 'newObj', className: bt, args: this.parseArgs() };
    }
    if (t.type === 'id') {
      if (this.peek().val === '(') {
        return { kind: 'call', callee: { kind: 'id', name: t.val }, args: this.parseArgs() };
      }
      return { kind: 'id', name: t.val };
    }
    throw new Error(this.fileName + ':' + t.line + ': unexpected token "' + t.val + '"');
  };

  // ---- Code Generator ----
  function isIntType(t) {
    return t === 'int' || t === 'byte' || t === 'short' || t === 'char' || t === 'long';
  }
  function is32IntType(t) {
    return t === 'int' || t === 'byte' || t === 'short' || t === 'char';
  }
  function isFloatType(t) {
    return t === 'float' || t === 'double';
  }

  var STD_CONST_TYPES = {
    Canvas: {
      UP: 'int', DOWN: 'int', LEFT: 'int', RIGHT: 'int', FIRE: 'int',
      KEY_NUM0: 'int', KEY_NUM1: 'int', KEY_NUM2: 'int', KEY_NUM3: 'int', KEY_NUM4: 'int',
      KEY_NUM5: 'int', KEY_NUM6: 'int', KEY_NUM7: 'int', KEY_NUM8: 'int', KEY_NUM9: 'int',
      KEY_STAR: 'int', KEY_POUND: 'int'
    },
    Graphics: { TOP: 'int', LEFT: 'int', RIGHT: 'int', BOTTOM: 'int', HCENTER: 'int', VCENTER: 'int' },
    Font: { FACE_SYSTEM: 'int', STYLE_PLAIN: 'int', SIZE_SMALL: 'int', SIZE_MEDIUM: 'int' },
    Command: { OK: 'int', CANCEL: 'int' },
    TextField: { ANY: 'int', NUMERIC: 'int' }
  };

  var STD_METHOD_TYPES = {
    Canvas: { getWidth: 'int', getHeight: 'int', getGameAction: 'int', setFullScreenMode: 'void', repaint: 'void', serviceRepaints: 'void' },
    MIDlet: { notifyDestroyed: 'void' },
    Image: { getWidth: 'int', getHeight: 'int', createImage: 'Image', createRGBImage: 'Image' },
    Vector: { size: 'int' },
    Random: { nextInt: 'int', nextFloat: 'float' },
    Integer: { parseInt: 'int' },
    System: { currentTimeMillis: 'long' },
    Math: { abs: 'float', min: 'float', max: 'float', sin: 'double', cos: 'double', sqrt: 'double', floor: 'double', ceil: 'double' },
    String: { valueOf: 'String', length: 'int', indexOf: 'int', charAt: 'char', equals: 'boolean', equalsIgnoreCase: 'boolean', startsWith: 'boolean', substring: 'String', trim: 'String', toLowerCase: 'String' }
  };

  function compileSources(sources) {
    // Pass 1: parse all files
    var classes = [];
    var classMap = Object.create(null);
    for (var i = 0; i < sources.length; i++) {
      var tokens = tokenize(sources[i].code);
      var parser = new Parser(tokens, sources[i].name);
      var parsed = parser.parseCompilationUnit();
      for (var j = 0; j < parsed.length; j++) {
        classes.push(parsed[j]);
        classMap[parsed[j].name] = parsed[j];
      }
    }

    // Build symbol tables
    var sym = Object.create(null);
    for (i = 0; i < classes.length; i++) {
      var c = classes[i];
      var s = { fields: Object.create(null), methods: Object.create(null), superClass: c.superClass };
      for (j = 0; j < c.fields.length; j++) {
        s.fields[c.fields[j].name] = { type: c.fields[j].type.raw, isStatic: !!c.fields[j].mods.static };
      }
      for (j = 0; j < c.methods.length; j++) {
        s.methods[c.methods[j].name] = { ret: c.methods[j].retType.raw, isStatic: !!c.methods[j].mods.static };
      }
      sym[c.name] = s;
    }

    function lookupField(className, name) {
      var cur = className;
      while (cur) {
        if (sym[cur] && sym[cur].fields[name]) {
          return { owner: cur, info: sym[cur].fields[name] };
        }
        if (STD_CONST_TYPES[cur] && STD_CONST_TYPES[cur][name]) {
          return { owner: cur, info: { type: STD_CONST_TYPES[cur][name], isStatic: true } };
        }
        cur = sym[cur] ? sym[cur].superClass : null;
      }
      return null;
    }

    function lookupMethod(className, name) {
      var cur = className;
      while (cur) {
        if (sym[cur] && sym[cur].methods[name]) {
          return { owner: cur, info: sym[cur].methods[name] };
        }
        if (STD_METHOD_TYPES[cur] && STD_METHOD_TYPES[cur][name]) {
          var isSt = (cur === 'Canvas' ? false : (cur === 'Math' || cur === 'Integer' || cur === 'System' || cur === 'Image' && (name === 'createImage' || name === 'createRGBImage')));
          return { owner: cur, info: { ret: STD_METHOD_TYPES[cur][name], isStatic: isSt } };
        }
        cur = sym[cur] ? sym[cur].superClass : null;
      }
      return null;
    }

    function isKnownClass(name) {
      return !!(classMap[name] || global.J2ME.stdClasses[name]);
    }

    function emitClass(cls) {
      var scopes = [];
      var inStatic = false;
      var inAsync = false;

      function pushScope() { scopes.push(Object.create(null)); }
      function popScope() { scopes.pop(); }
      function defLocal(name, type) { scopes[scopes.length - 1][name] = type; }
      function getLocal(name) {
        for (var k = scopes.length - 1; k >= 0; k--) {
          if (scopes[k][name]) return scopes[k][name];
        }
        return null;
      }

      function inferType(node) {
        if (!node) return 'void';
        switch (node.kind) {
          case 'num': return node.numType;
          case 'str': return 'String';
          case 'char': return 'char';
          case 'bool': return 'boolean';
          case 'null': return 'null';
          case 'this': return cls.name;
          case 'paren': return inferType(node.expr);
          case 'cast': return node.type.raw;
          case 'id': {
            var lt = getLocal(node.name);
            if (lt) return lt;
            var fi = lookupField(cls.name, node.name);
            if (fi) return fi.info.type;
            if (isKnownClass(node.name)) return '@class:' + node.name;
            return 'unknown';
          }
          case 'member': {
            if (node.name === 'length') return 'int';
            var ot = inferType(node.obj);
            if (ot && ot.indexOf('@class:') === 0) {
              var cn = ot.slice(7);
              var cfi = lookupField(cn, node.name);
              return cfi ? cfi.info.type : 'unknown';
            }
            if (ot && ot !== 'unknown') {
              var ofi = lookupField(ot, node.name);
              return ofi ? ofi.info.type : 'unknown';
            }
            return 'unknown';
          }
          case 'index': {
            var at = inferType(node.obj);
            if (at && at.endsWith('[]')) return at.slice(0, -2);
            return 'unknown';
          }
          case 'call': {
            if (node.callee.kind === 'id') {
              var mi = lookupMethod(cls.name, node.callee.name);
              return mi ? mi.info.ret : 'unknown';
            }
            var mName = node.callee.name;
            var rt = inferType(node.callee.obj);
            if (rt && rt.indexOf('@class:') === 0) {
              var cName = rt.slice(7);
              if (cName === 'Math' && (mName === 'min' || mName === 'max' || mName === 'abs')) {
                var allInt = node.args.every(function (a) { return isIntType(inferType(a)); });
                return allInt ? 'int' : 'float';
              }
              var cmi = lookupMethod(cName, mName);
              return cmi ? cmi.info.ret : 'unknown';
            }
            if (STD_METHOD_TYPES.String[mName]) return STD_METHOD_TYPES.String[mName];
            if (rt && rt !== 'unknown') {
              var omi = lookupMethod(rt, mName);
              return omi ? omi.info.ret : 'unknown';
            }
            return 'unknown';
          }
          case 'newObj': return node.className;
          case 'newArr': return node.base + '[]'.repeat(node.dims.length);
          case 'newArrInit': return node.base + '[]'.repeat(node.dims);
          case 'unary':
            if (node.op === '!') return 'boolean';
            if (node.op === '~') return 'int';
            return inferType(node.expr);
          case 'post': return inferType(node.expr);
          case 'ternary': {
            var tt = inferType(node.thenE);
            var et = inferType(node.elseE);
            if (tt === 'String' || et === 'String') return 'String';
            if (isFloatType(tt) || isFloatType(et)) return 'float';
            return tt;
          }
          case 'bin': {
            var op = node.op;
            if (op === '==' || op === '!=' || op === '<' || op === '>' || op === '<=' || op === '>=' || op === 'instanceof' || op === '&&' || op === '||') return 'boolean';
            if (op === '&' || op === '|' || op === '^' || op === '<<' || op === '>>' || op === '>>>') return 'int';
            var lT = inferType(node.left);
            var rT = inferType(node.right);
            if (op === '+' && (lT === 'String' || rT === 'String')) return 'String';
            if (lT === 'double' || rT === 'double') return 'double';
            if (lT === 'float' || rT === 'float') return 'float';
            if (lT === 'long' || rT === 'long') return 'long';
            if (is32IntType(lT) && is32IntType(rT)) return 'int';
            return lT !== 'unknown' ? lT : rT;
          }
          case 'assign': return inferType(node.left);
          default: return 'unknown';
        }
      }

      function emitInit(node, typeRaw) {
        if (node.kind === 'arrInit') {
          var elemType = typeRaw.endsWith('[]') ? typeRaw.slice(0, -2) : typeRaw;
          var parts = [];
          for (var k = 0; k < node.items.length; k++) {
            parts.push(emitInit(node.items[k], elemType));
          }
          if (!elemType.endsWith('[]') && (elemType === 'int' || elemType === 'byte' || elemType === 'float')) {
            return 'J.initTypedArray("' + elemType + '", [' + parts.join(', ') + '])';
          }
          return '[' + parts.join(', ') + ']';
        }
        return emitExpr(node);
      }

      function emitExpr(node) {
        switch (node.kind) {
          case 'num': return String(node.val);
          case 'str': return JSON.stringify(node.val);
          case 'char': return String(node.val);
          case 'bool': return node.val ? 'true' : 'false';
          case 'null': return 'null';
          case 'this': return 'this';
          case 'paren': return '(' + emitExpr(node.expr) + ')';
          case 'id': {
            if (getLocal(node.name)) return node.name;
            var fi = lookupField(cls.name, node.name);
            if (fi) {
              if (fi.info.isStatic) return fi.owner + '.' + node.name;
              if (!inStatic) return 'this.' + node.name;
            }
            return node.name;
          }
          case 'member':
            return emitExpr(node.obj) + '.' + node.name;
          case 'index':
            return emitExpr(node.obj) + '[' + emitExpr(node.idx) + ']';
          case 'cast': {
            var inner = emitExpr(node.expr);
            if (node.type.dims === 0 && node.type.base === 'byte') return 'J.toByte(' + inner + ')';
            if (node.type.dims === 0 && node.type.base === 'int') return 'J.toInt(' + inner + ')';
            if (node.type.dims === 0 && (node.type.base === 'float' || node.type.base === 'double')) return '(+(' + inner + '))';
            return '(' + inner + ')';
          }
          case 'unary':
            if (node.op === '++' || node.op === '--') return node.op + emitExpr(node.expr);
            return node.op + '(' + emitExpr(node.expr) + ')';
          case 'post':
            return emitExpr(node.expr) + node.op;
          case 'ternary':
            return '(' + emitExpr(node.cond) + ' ? ' + emitExpr(node.thenE) + ' : ' + emitExpr(node.elseE) + ')';
          case 'bin': {
            var l = emitExpr(node.left);
            var r = emitExpr(node.right);
            var lt = inferType(node.left);
            var rt = inferType(node.right);
            var op = node.op;
            if (op === '==') return '(' + l + ' === ' + r + ')';
            if (op === '!=') return '(' + l + ' !== ' + r + ')';
            if (op === '/' && isIntType(lt) && isIntType(rt)) return 'J.idiv(' + l + ', ' + r + ')';
            if (op === '%' && isIntType(lt) && isIntType(rt)) return 'J.irem(' + l + ', ' + r + ')';
            if (op === '*' && is32IntType(lt) && is32IntType(rt)) return 'J.imul(' + l + ', ' + r + ')';
            return '(' + l + ' ' + op + ' ' + r + ')';
          }
          case 'assign': {
            var al = emitExpr(node.left);
            var ar = emitExpr(node.right);
            var alt = inferType(node.left);
            var art = inferType(node.right);
            if (node.op === '=' && alt === 'byte') return '(' + al + ' = J.toByte(' + ar + '))';
            if (node.op === '/=' && isIntType(alt) && isIntType(art)) return '(' + al + ' = J.idiv(' + al + ', ' + ar + '))';
            if (node.op === '*=' && is32IntType(alt) && is32IntType(art)) return '(' + al + ' = J.imul(' + al + ', ' + ar + '))';
            return '(' + al + ' ' + node.op + ' ' + ar + ')';
          }
          case 'newObj': {
            var na = node.args.map(emitExpr).join(', ');
            if (node.className === 'Object' && na.length === 0) return 'new J.JObject()';
            return 'new ' + node.className + '(' + na + ')';
          }
          case 'newArr': {
            var dParts = [];
            for (var dk = 0; dk < node.dims.length; dk++) {
              if (node.dims[dk] !== null) dParts.push(emitExpr(node.dims[dk]));
            }
            return 'J.newArray("' + node.base + '", [' + dParts.join(', ') + '])';
          }
          case 'newArrInit':
            return emitInit(node.init, node.base + '[]'.repeat(node.dims));
          case 'call': {
            var argsJS = node.args.map(emitExpr);
            if (node.callee.kind === 'id') {
              var mi = lookupMethod(cls.name, node.callee.name);
              var prefix = '';
              if (mi) prefix = mi.info.isStatic ? (mi.owner + '.') : 'this.';
              return prefix + node.callee.name + '(' + argsJS.join(', ') + ')';
            }
            var mName = node.callee.name;
            var objJS = emitExpr(node.callee.obj);
            // Special Thread.sleep and Object.wait inside async run()
            if (node.callee.obj.kind === 'id' && node.callee.obj.name === 'Thread' && mName === 'sleep') {
              return (inAsync ? 'await ' : '') + 'Thread.sleep(' + argsJS.join(', ') + ')';
            }
            if (inAsync && mName === 'wait' && argsJS.length === 0) {
              return 'await ' + objJS + '.wait()';
            }
            if (node.callee.obj.kind === 'id' && node.callee.obj.name === 'String' && mName === 'valueOf' && argsJS.length === 1) {
              if (inferType(node.args[0]) === 'char') return 'String.fromCharCode(' + argsJS[0] + ')';
              return 'J.strVal(' + argsJS[0] + ')';
            }
            // String methods
            if (mName === 'equals' && argsJS.length === 1) return 'J.strEq(' + objJS + ', ' + argsJS[0] + ')';
            if (mName === 'equalsIgnoreCase' && argsJS.length === 1) return 'J.strEqIgnoreCase(' + objJS + ', ' + argsJS[0] + ')';
            if (mName === 'length' && argsJS.length === 0) return '(' + objJS + ').length';
            if (mName === 'charAt' && argsJS.length === 1) return '(' + objJS + ').charCodeAt(' + argsJS[0] + ')';
            if (mName === 'indexOf' && argsJS.length >= 1) {
              var arg0t = inferType(node.args[0]);
              if (arg0t === 'char') argsJS[0] = 'String.fromCharCode(' + argsJS[0] + ')';
            }
            if (mName === 'getResourceAsStream' && argsJS.length === 1 &&
                node.callee.obj.kind === 'member' && node.callee.obj.name === 'class') {
              return 'J.getResourceAsStream(' + argsJS[0] + ')';
            }
            return objJS + '.' + mName + '(' + argsJS.join(', ') + ')';
          }
          default:
            throw new Error('Unhandled expr kind: ' + node.kind);
        }
      }

      function emitStmt(stmt, indent) {
        if (!stmt) return '';
        var pad = indent || '  ';
        switch (stmt.kind) {
          case 'empty': return '';
          case 'block': {
            pushScope();
            var lines = [];
            for (var k = 0; k < stmt.stmts.length; k++) {
              lines.push(emitStmt(stmt.stmts[k], pad + '  '));
            }
            popScope();
            return '{\n' + lines.join('\n') + '\n' + pad + '}';
          }
          case 'varDecl': {
            var out = [];
            for (var vk = 0; vk < stmt.vars.length; vk++) {
              var v = stmt.vars[vk];
              defLocal(v.name, v.type.raw);
              if (v.init) out.push(pad + 'let ' + v.name + ' = ' + emitInit(v.init, v.type.raw) + ';');
              else out.push(pad + 'let ' + v.name + ' = ' + defaultValue(v.type.raw) + ';');
            }
            return out.join('\n');
          }
          case 'expr': return pad + emitExpr(stmt.expr) + ';';
          case 'if': {
            var s = pad + 'if (' + emitExpr(stmt.cond) + ') ' + emitStmt(stmt.thenS, pad).trimStart();
            if (stmt.elseS) s += ' else ' + emitStmt(stmt.elseS, pad).trimStart();
            return s;
          }
          case 'while':
            return pad + 'while (' + emitExpr(stmt.cond) + ') ' + emitStmt(stmt.body, pad).trimStart();
          case 'for': {
            pushScope();
            var fi = '';
            if (stmt.init) {
              if (stmt.init.kind === 'varDecl') {
                var vp = [];
                for (var fk = 0; fk < stmt.init.vars.length; fk++) {
                  var fv = stmt.init.vars[fk];
                  defLocal(fv.name, fv.type.raw);
                  vp.push(fv.name + ' = ' + (fv.init ? emitInit(fv.init, fv.type.raw) : defaultValue(fv.type.raw)));
                }
                fi = 'let ' + vp.join(', ');
              } else {
                fi = stmt.init.list.map(emitExpr).join(', ');
              }
            }
            var fc = stmt.cond ? emitExpr(stmt.cond) : '';
            var fu = stmt.upd ? stmt.upd.map(emitExpr).join(', ') : '';
            var fb = emitStmt(stmt.body, pad).trimStart();
            popScope();
            return pad + 'for (' + fi + '; ' + fc + '; ' + fu + ') ' + fb;
          }
          case 'return':
            return stmt.expr ? (pad + 'return ' + emitExpr(stmt.expr) + ';') : (pad + 'return;');
          case 'break': return pad + 'break;';
          case 'continue': return pad + 'continue;';
          case 'throw': return pad + 'throw ' + emitExpr(stmt.expr) + ';';
          case 'switch': {
            var swLines = [pad + 'switch (' + emitExpr(stmt.expr) + ') {'];
            for (var sci = 0; sci < stmt.cases.length; sci++) {
              var sc = stmt.cases[sci];
              swLines.push(pad + '  ' + (sc.test ? ('case ' + emitExpr(sc.test) + ':') : 'default:'));
              for (var ssi = 0; ssi < sc.stmts.length; ssi++) {
                swLines.push(emitStmt(sc.stmts[ssi], pad + '    '));
              }
            }
            swLines.push(pad + '}');
            return swLines.join('\n');
          }
          case 'synchronized':
            return pad + emitStmt(stmt.body, pad).trimStart();
          case 'try': {
            var ts = pad + 'try ' + emitStmt(stmt.body, pad).trimStart();
            for (var ck = 0; ck < stmt.catches.length; ck++) {
              var c = stmt.catches[ck];
              pushScope();
              defLocal(c.name, c.type.raw);
              ts += ' catch (' + c.name + ') ' + emitStmt(c.body, pad).trimStart();
              popScope();
            }
            if (stmt.fin) ts += ' finally ' + emitStmt(stmt.fin, pad).trimStart();
            return ts;
          }
          default:
            throw new Error('Unhandled stmt kind: ' + stmt.kind);
        }
      }

      function defaultValue(t) {
        if (t === 'boolean') return 'false';
        if (isIntType(t) || isFloatType(t)) return '0';
        return 'null';
      }

      var code = [];
      var instFields = cls.fields.filter(function (f) { return !f.mods.static; });
      var staticFields = cls.fields.filter(function (f) { return !!f.mods.static; });

      var ext = cls.superClass ? (' extends ' + cls.superClass) : '';
      code.push('class ' + cls.name + ext + ' {');

      // Constructor(s) — JS allows 1 constructor (and all classes here have 0 or 1!)
      var ctor = cls.ctors[0] || { params: [], body: { kind: 'block', stmts: [] } };
      inStatic = false;
      inAsync = false;
      pushScope();
      var cpNames = ctor.params.map(function (p) { defLocal(p.name, p.type.raw); return p.name; });
      code.push('  constructor(' + cpNames.join(', ') + ') {');
      if (cls.superClass) code.push('    super();');
      for (var ik = 0; ik < instFields.length; ik++) {
        var f = instFields[ik];
        if (f.init) code.push('    this.' + f.name + ' = ' + emitInit(f.init, f.type.raw) + ';');
        else code.push('    this.' + f.name + ' = ' + defaultValue(f.type.raw) + ';');
      }
      for (var sk = 0; sk < ctor.body.stmts.length; sk++) {
        code.push(emitStmt(ctor.body.stmts[sk], '    '));
      }
      code.push('  }');
      popScope();

      // Methods (with arity-based overload dispatch when needed)
      var methodGroups = Object.create(null);
      for (var mk = 0; mk < cls.methods.length; mk++) {
        var m = cls.methods[mk];
        if (!m.body) continue;
        if (!methodGroups[m.name]) methodGroups[m.name] = [];
        methodGroups[m.name].push(m);
      }
      var groupNames = Object.keys(methodGroups);
      for (var gni = 0; gni < groupNames.length; gni++) {
        var gName = groupNames[gni];
        var grp = methodGroups[gName];
        if (grp.length === 1) {
          var sm = grp[0];
          inStatic = !!sm.mods.static;
          inAsync = ((cls.name === 'GameCanvas' || cls.name === 'SoundManager') && sm.name === 'run');
          pushScope();
          var mpNames = sm.params.map(function (p) { defLocal(p.name, p.type.raw); return p.name; });
          var prefix = (inStatic ? 'static ' : '') + (inAsync ? 'async ' : '');
          code.push('  ' + prefix + sm.name + '(' + mpNames.join(', ') + ') {');
          for (var bsi = 0; bsi < sm.body.stmts.length; bsi++) {
            code.push(emitStmt(sm.body.stmts[bsi], '    '));
          }
          code.push('  }');
          popScope();
        } else {
          var isGrpStatic = !!grp[0].mods.static;
          var dispTarget = isGrpStatic ? cls.name : 'this';
          code.push('  ' + (isGrpStatic ? 'static ' : '') + gName + '() {');
          for (var oi = 0; oi < grp.length; oi++) {
            var om = grp[oi];
            var arity = om.params.length;
            var callArgs = [];
            for (var ai = 0; ai < arity; ai++) callArgs.push('arguments[' + ai + ']');
            code.push('    if (arguments.length === ' + arity + ') return ' + dispTarget + '.' + gName + '$' + arity + '(' + callArgs.join(', ') + ');');
          }
          code.push('  }');
          for (var oi2 = 0; oi2 < grp.length; oi2++) {
            var om2 = grp[oi2];
            inStatic = !!om2.mods.static;
            inAsync = false;
            pushScope();
            var opNames = om2.params.map(function (p) { defLocal(p.name, p.type.raw); return p.name; });
            code.push('  ' + (inStatic ? 'static ' : '') + om2.name + '$' + om2.params.length + '(' + opNames.join(', ') + ') {');
            for (var obsi = 0; obsi < om2.body.stmts.length; obsi++) {
              code.push(emitStmt(om2.body.stmts[obsi], '    '));
            }
            code.push('  }');
            popScope();
          }
        }
      }

      code.push('}');

      // Static field init deferred to a separate list so cross-class refs resolve cleanly
      var staticInits = [];
      inStatic = true;
      inAsync = false;
      pushScope();
      for (var sfk = 0; sfk < staticFields.length; sfk++) {
        var sf = staticFields[sfk];
        var valExpr = sf.init ? emitInit(sf.init, sf.type.raw) : defaultValue(sf.type.raw);
        staticInits.push(cls.name + '.' + sf.name + ' = ' + valExpr + ';');
      }
      popScope();

      return { classCode: code.join('\n'), staticInits: staticInits, name: cls.name };
    }

    // Order classes so base classes come first (already satisfied by stdClasses)
    var emitted = classes.map(emitClass);
    var classNames = emitted.map(function (e) { return e.name; });
    var allStaticInits = [];
    for (i = 0; i < emitted.length; i++) {
      for (j = 0; j < emitted[i].staticInits.length; j++) allStaticInits.push(emitted[i].staticInits[j]);
    }

    var stdKeys = Object.keys(global.J2ME.stdClasses);
    var preamble = stdKeys.map(function (k) { return 'const ' + k + ' = J.stdClasses.' + k + ';'; }).join('\n');
    var fullJs = [
      '"use strict";',
      preamble,
      emitted.map(function (e) { return e.classCode; }).join('\n\n'),
      allStaticInits.join('\n'),
      'return { ' + classNames.join(', ') + ' };'
    ].join('\n\n');

    return { js: fullJs, classNames: classNames };
  }

  global.J2MECompiler = {
    tokenize: tokenize,
    compileSources: compileSources
  };
})(typeof window !== 'undefined' ? window : globalThis);
