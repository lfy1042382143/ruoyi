-- ----------------------------
-- RuoYi-AI 智能助手模块数据库脚本
-- 适用：RuoYi-Vue 3.9.3（MySQL 5.7+ / 8.x）
-- 使用：先执行 ry_20261117.sql，再执行本脚本
-- ----------------------------

-- ----------------------------
-- 1. AI 会话表
-- ----------------------------
drop table if exists ai_conversation;
create table ai_conversation (
  conversation_id bigint(20)    not null auto_increment    comment '会话ID',
  user_id         bigint(20)    not null                   comment '所属用户ID',
  title           varchar(200)  not null default '新对话'   comment '会话标题',
  role_code       varchar(32)   not null default 'general' comment '提示词角色编码',
  message_count   int(11)       not null default 0         comment '消息条数',
  status          char(1)       not null default '0'       comment '状态（0正常 1删除）',
  create_by       varchar(64)   default ''                 comment '创建者',
  create_time     datetime                                 comment '创建时间',
  update_by       varchar(64)   default ''                 comment '更新者',
  update_time     datetime                                 comment '更新时间',
  remark          varchar(500)  default null               comment '备注',
  primary key (conversation_id),
  key idx_ai_conversation_user (user_id, status, update_time)
) engine=innodb auto_increment=1 comment = 'AI会话表';

-- ----------------------------
-- 2. AI 消息表
-- ----------------------------
drop table if exists ai_message;
create table ai_message (
  message_id      bigint(20)    not null auto_increment    comment '消息ID',
  conversation_id bigint(20)    not null                   comment '会话ID',
  role            varchar(16)   not null                   comment '角色（user/assistant）',
  content         longtext      not null                   comment '消息内容',
  latency_ms      bigint(20)    default null               comment '响应耗时（毫秒）',
  create_time     datetime                                 comment '创建时间',
  primary key (message_id),
  key idx_ai_message_conversation (conversation_id, message_id)
) engine=innodb auto_increment=1 comment = 'AI消息表';

-- ----------------------------
-- 3. AI 调用日志表
-- ----------------------------
drop table if exists ai_chat_log;
create table ai_chat_log (
  log_id          bigint(20)    not null auto_increment    comment '日志ID',
  conversation_id bigint(20)    default null               comment '会话ID',
  user_id         bigint(20)    default null               comment '用户ID',
  user_name       varchar(64)   default ''                 comment '登录名',
  role_code       varchar(32)   default ''                 comment '提示词角色',
  model           varchar(100)  default ''                 comment '模型名称',
  prompt          text                                     comment '用户输入',
  completion      text                                     comment '模型输出',
  latency_ms      bigint(20)    default 0                  comment '耗时（毫秒）',
  status          char(1)       default '0'                comment '状态（0成功 1失败）',
  error_msg       varchar(500)  default null               comment '错误信息',
  create_by       varchar(64)   default ''                 comment '创建者',
  create_time     datetime                                 comment '创建时间',
  primary key (log_id),
  key idx_ai_log_create_time (create_time),
  key idx_ai_log_user (user_id)
) engine=innodb auto_increment=1 comment = 'AI调用日志表';

-- ----------------------------
-- 4. 菜单与权限初始化（菜单ID 200-205，未与若依默认菜单冲突）
-- ----------------------------
insert into sys_menu values('200', 'AI 智能助手', '0',    '5', 'ai',              null, '', '', 1, 1, 'M', '0', '0', '',                  'ai',       'admin', sysdate(), '', null, 'AI智能助手目录');
insert into sys_menu values('201', 'AI 对话',     '200',  '1', 'chat',            'ai/chat/index', '', '', 1, 1, 'C', '0', '0', 'ai:chat:list',   'message',  'admin', sysdate(), '', null, 'AI对话菜单');
insert into sys_menu values('202', '调用日志',    '200',  '2', 'log',             'ai/log/index',  '', '', 1, 1, 'C', '0', '0', 'ai:log:list',    'log',      'admin', sysdate(), '', null, 'AI调用日志菜单');
insert into sys_menu values('203', '删除会话',    '201',  '1', '',                null, '', '', 1, 1, 'F', '0', '0', 'ai:chat:remove', '#',        'admin', sysdate(), '', null, '删除AI会话按钮');
insert into sys_menu values('204', '删除日志',    '202',  '1', '',                null, '', '', 1, 1, 'F', '0', '0', 'ai:log:remove',  '#',        'admin', sysdate(), '', null, '删除AI调用日志按钮');

-- 给普通角色（role_id = 2）分配 AI 菜单权限；管理员（role_id = 1）默认拥有全部权限
insert ignore into sys_role_menu values ('2', '200'), ('2', '201'), ('2', '202'), ('2', '203');
